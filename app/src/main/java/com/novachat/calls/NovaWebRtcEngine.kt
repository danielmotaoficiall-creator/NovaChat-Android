package com.novachat.calls

import android.content.Context
import android.media.AudioManager
import com.novachat.model.CallMediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

data class WebRtcUiState(
    val eglContext: EglBase.Context? = null,
    val localVideoTrack: VideoTrack? = null,
    val remoteVideoTrack: VideoTrack? = null,
    val isConnected: Boolean = false,
    val isFrontCamera: Boolean = true
)

class NovaWebRtcEngine(
    private val context: Context,
    private val onLocalOffer: (String) -> Unit,
    private val onLocalAnswer: (String) -> Unit,
    private val onLocalIceCandidate: (mid: String, index: Int, candidate: String) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: () -> Unit
) {
    private val _uiState = MutableStateFlow(WebRtcUiState())
    val uiState: StateFlow<WebRtcUiState> = _uiState.asStateFlow()

    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeaker: Boolean = false

    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null

    private var remoteDescriptionSet = false
    private val pendingIceCandidates = mutableListOf<IceCandidate>()
    private val lock = Any()
    private var disposed = false

    fun start(mediaType: CallMediaType, isCaller: Boolean) {
        synchronized(lock) {
            if (disposed || peerConnection != null) return
            ensureFactoryInitialized(context.applicationContext)

            val egl = EglBase.create()
            eglBase = egl

            val encoderFactory = DefaultVideoEncoderFactory(egl.eglBaseContext, true, true)
            val decoderFactory = DefaultVideoDecoderFactory(egl.eglBaseContext)
            val pcFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(encoderFactory)
                .setVideoDecoderFactory(decoderFactory)
                .createPeerConnectionFactory()
            factory = pcFactory

            configureAudio(speakerOn = mediaType == CallMediaType.VIDEO)

            val iceServers = listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer()
            )
            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }

            val pc = pcFactory.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate?) {
                    candidate ?: return
                    onLocalIceCandidate(candidate.sdpMid, candidate.sdpMLineIndex, candidate.sdp)
                }

                override fun onTrack(transceiver: RtpTransceiver?) {
                    val track = transceiver?.receiver?.track()
                    if (track is VideoTrack) {
                        track.setEnabled(true)
                        _uiState.value = _uiState.value.copy(remoteVideoTrack = track)
                    }
                }

                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    val track = receiver?.track()
                    if (track is VideoTrack) {
                        track.setEnabled(true)
                        _uiState.value = _uiState.value.copy(remoteVideoTrack = track)
                    }
                }

                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            _uiState.value = _uiState.value.copy(isConnected = true)
                            onConnected()
                        }
                        PeerConnection.IceConnectionState.FAILED,
                        PeerConnection.IceConnectionState.CLOSED -> {
                            _uiState.value = _uiState.value.copy(isConnected = false)
                            onDisconnected()
                        }
                        else -> Unit
                    }
                }

                override fun onSignalingChange(p0: PeerConnection.SignalingState?) = Unit
                override fun onIceConnectionReceivingChange(p0: Boolean) = Unit
                override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) = Unit
                override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) = Unit
                override fun onAddStream(p0: MediaStream?) = Unit
                override fun onRemoveStream(p0: MediaStream?) = Unit
                override fun onDataChannel(p0: DataChannel?) = Unit
                override fun onRenegotiationNeeded() = Unit
            }) ?: return

            peerConnection = pc

            // Local audio track
            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            val aSrc = pcFactory.createAudioSource(audioConstraints)
            val aTrack = pcFactory.createAudioTrack("ARDAMSa0", aSrc).apply { setEnabled(true) }
            audioSource = aSrc
            localAudioTrack = aTrack
            pc.addTrack(aTrack, listOf("novachat_stream"))

            // Local video track (for video calls)
            if (mediaType == CallMediaType.VIDEO) {
                val capturer = createCameraCapturer(context.applicationContext)
                if (capturer != null) {
                    val helper = SurfaceTextureHelper.create("NovaCaptureThread", egl.eglBaseContext)
                    val vSrc = pcFactory.createVideoSource(capturer.isScreencast)
                    capturer.initialize(helper, context.applicationContext, vSrc.capturerObserver)
                    runCatching { capturer.startCapture(640, 480, 24) }
                    val vTrack = pcFactory.createVideoTrack("ARDAMSv0", vSrc).apply { setEnabled(true) }
                    videoCapturer = capturer
                    surfaceTextureHelper = helper
                    videoSource = vSrc
                    localVideoTrack = vTrack
                    pc.addTrack(vTrack, listOf("novachat_stream"))
                }
            }

            _uiState.value = WebRtcUiState(
                eglContext = egl.eglBaseContext,
                localVideoTrack = localVideoTrack,
                remoteVideoTrack = null,
                isConnected = false,
                isFrontCamera = true
            )

            if (isCaller) {
                val offerConstraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(
                        MediaConstraints.KeyValuePair(
                            "OfferToReceiveVideo",
                            if (mediaType == CallMediaType.VIDEO) "true" else "false"
                        )
                    )
                }
                pc.createOffer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        desc ?: return
                        pc.setLocalDescription(SimpleSdpObserver(), desc)
                        onLocalOffer(desc.description)
                    }
                }, offerConstraints)
            }
        }
    }

    fun handleRemoteOfferAndCreateAnswer(sdp: String, isVideo: Boolean) {
        synchronized(lock) {
            val pc = peerConnection ?: return
            val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, sdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    synchronized(lock) {
                        remoteDescriptionSet = true
                        flushPendingIceCandidates()
                    }
                    val constraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideo) "true" else "false"))
                    }
                    pc.createAnswer(object : SimpleSdpObserver() {
                        override fun onCreateSuccess(answer: SessionDescription?) {
                            answer ?: return
                            pc.setLocalDescription(SimpleSdpObserver(), answer)
                            onLocalAnswer(answer.description)
                        }
                    }, constraints)
                }
            }, remoteDesc)
        }
    }

    fun handleRemoteAnswer(sdp: String) {
        synchronized(lock) {
            val pc = peerConnection ?: return
            if (remoteDescriptionSet) return
            val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sdp)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    synchronized(lock) {
                        remoteDescriptionSet = true
                        flushPendingIceCandidates()
                    }
                }
            }, remoteDesc)
        }
    }

    fun addRemoteIceCandidate(mid: String, index: Int, candidateSdp: String) {
        synchronized(lock) {
            val ice = IceCandidate(mid, index, candidateSdp)
            if (remoteDescriptionSet) {
                peerConnection?.addIceCandidate(ice)
            } else {
                pendingIceCandidates.add(ice)
            }
        }
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setSpeakerphone(enabled: Boolean) {
        @Suppress("DEPRECATION")
        runCatching { audioManager?.isSpeakerphoneOn = enabled }
    }

    fun setCameraEnabled(enabled: Boolean) {
        localVideoTrack?.setEnabled(enabled)
    }

    fun switchCamera() {
        videoCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFront: Boolean) {
                _uiState.value = _uiState.value.copy(isFrontCamera = isFront)
            }

            override fun onCameraSwitchError(error: String?) = Unit
        })
    }

    fun dispose() {
        synchronized(lock) {
            if (disposed) return
            disposed = true
            pendingIceCandidates.clear()
            runCatching { videoCapturer?.stopCapture() }
            runCatching { videoCapturer?.dispose() }
            runCatching { surfaceTextureHelper?.dispose() }
            runCatching { localVideoTrack?.dispose() }
            runCatching { videoSource?.dispose() }
            runCatching { localAudioTrack?.dispose() }
            runCatching { audioSource?.dispose() }
            runCatching { peerConnection?.close() }
            runCatching { peerConnection?.dispose() }
            runCatching { factory?.dispose() }
            runCatching { eglBase?.release() }

            videoCapturer = null
            surfaceTextureHelper = null
            localVideoTrack = null
            videoSource = null
            localAudioTrack = null
            audioSource = null
            peerConnection = null
            factory = null
            eglBase = null
            _uiState.value = WebRtcUiState()

            restoreAudio()
        }
    }

    private fun flushPendingIceCandidates() {
        val pc = peerConnection ?: return
        pendingIceCandidates.forEach { pc.addIceCandidate(it) }
        pendingIceCandidates.clear()
    }

    private fun configureAudio(speakerOn: Boolean) {
        runCatching {
            val am = audioManager ?: return
            previousAudioMode = am.mode
            @Suppress("DEPRECATION")
            previousSpeaker = am.isSpeakerphoneOn
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = speakerOn
        }
    }

    private fun restoreAudio() {
        runCatching {
            val am = audioManager ?: return
            am.mode = previousAudioMode
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = previousSpeaker
        }
    }

    private fun createCameraCapturer(appContext: Context): CameraVideoCapturer? {
        val enumerator = if (Camera2Enumerator.isSupported(appContext)) {
            Camera2Enumerator(appContext)
        } else {
            Camera1Enumerator(true)
        }
        val names = enumerator.deviceNames
        val front = names.firstOrNull { enumerator.isFrontFacing(it) }
        val fallback = names.firstOrNull()
        val chosen = front ?: fallback ?: return null
        return runCatching { enumerator.createCapturer(chosen, null) }.getOrNull()
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }

    companion object {
        @Volatile
        private var factoryInitialized = false

        private fun ensureFactoryInitialized(appContext: Context) {
            if (factoryInitialized) return
            synchronized(this) {
                if (factoryInitialized) return
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(appContext)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
                factoryInitialized = true
            }
        }
    }
}
