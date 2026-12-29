package com.novachat.data

import com.novachat.model.ArtKind
import com.novachat.model.AvatarStyle
import com.novachat.model.CallDirection
import com.novachat.model.CallMediaType
import com.novachat.model.CallRecord
import com.novachat.model.ChatCategory
import com.novachat.model.ChatMessage
import com.novachat.model.ChatThread
import com.novachat.model.ContactPerson
import com.novachat.model.GroupDetail
import com.novachat.model.GroupMember
import com.novachat.model.MediaDocument
import com.novachat.model.MediaPhoto
import com.novachat.model.MediaVideo
import com.novachat.model.MessageType
import com.novachat.model.SharedLink
import com.novachat.model.StoryItem

object NovaSeedRepository {

    val avatarMota = AvatarStyle("MP", 0xFF3B47E0, 0xFF6366F1)
    val avatarAna = AvatarStyle("AS", 0xFF4F5BFF, 0xFF818CF8)
    val avatarFamilia = AvatarStyle("FS", 0xFF0D9488, 0xFF2DD4BF)
    val avatarTrabalho = AvatarStyle("AT", 0xFF2563EB, 0xFF60A5FA)
    val avatarCarlos = AvatarStyle("CO", 0xFFD97706, 0xFFFBBF24)
    val avatarGalera = AvatarStyle("GG", 0xFF7C3AED, 0xFFA78BFA)
    val avatarCanal = AvatarStyle("AD", 0xFF334155, 0xFF64748B)
    val avatarEntregas = AvatarStyle("EP", 0xFF059669, 0xFF34D399)
    val avatarFernanda = AvatarStyle("FL", 0xFF7C3AED, 0xFFA78BFA)
    val avatarJuliana = AvatarStyle("JS", 0xFFEC4899, 0xFFF472B6)
    val avatarLucas = AvatarStyle("LP", 0xFF2563EB, 0xFF60A5FA)
    val avatarRicardo = AvatarStyle("RA", 0xFF475569, 0xFF94A3B8)

    fun initialChats(): List<ChatThread> = listOf(
        ChatThread(
            id = "ana",
            name = "Ana Souza",
            avatar = avatarAna,
            online = true,
            category = ChatCategory.DIRECT,
            time = "19:24",
            unreadCount = 2,
            typing = true,
            preview = "digitando...",
            messages = listOf(
                ChatMessage("m1", fromMe = false, text = "Oi Mota! Vi o novo app do NovaChat agora há pouco.", time = "19:19", reaction = "🔥"),
                ChatMessage("m2", fromMe = false, text = "Ficou absurdo de limpo no Lights Out OLED. Zero cara de template genérico!", time = "19:20"),
                ChatMessage("m3", fromMe = true, text = "Valeu demais, Ana! Calibramos a paleta pra OLED e unificamos toda a navegação em 4 abas.", time = "19:21", isRead = true),
                ChatMessage("m4", fromMe = false, type = MessageType.AUDIO, audioDuration = "0:18", time = "19:22"),
                ChatMessage("m5", fromMe = true, text = "Testa alternar os 3 temas lá na aba Você — Lights Out, Ink Dark e Ceramic.", time = "19:23", isRead = true, reaction = "❤️"),
                ChatMessage("m6", fromMe = false, text = "Acabei de testar! Bora fechar a sprint de Compose amanhã às 10h?", time = "19:24")
            )
        ),
        ChatThread(
            id = "familia",
            name = "Família Silva",
            avatar = avatarFamilia,
            online = false,
            category = ChatCategory.GROUP,
            membersLabel = "12 membros",
            time = "19:12",
            unreadCount = 3,
            preview = "Mãe: Vou chegar mais tarde pro jantar!",
            messages = listOf(
                ChatMessage("f1", fromMe = false, senderName = "Tio Marcos", text = "Quem vai levar a sobremesa hoje?", time = "18:55"),
                ChatMessage("f2", fromMe = true, text = "Tô passando na padaria agora, levo torta de limão.", time = "19:04", isRead = true, reaction = "👍"),
                ChatMessage("f3", fromMe = false, senderName = "Mãe", text = "Vou chegar mais tarde pro jantar! Guardem um pedaço.", time = "19:12")
            )
        ),
        ChatThread(
            id = "trabalho",
            name = "Amigos do Trabalho",
            avatar = avatarTrabalho,
            online = false,
            category = ChatCategory.GROUP,
            membersLabel = "24 membros",
            time = "18:50",
            unreadCount = 1,
            preview = "Lucas: Build do Android 15 passou sem warnings",
            messages = listOf(
                ChatMessage("t1", fromMe = false, senderName = "Lucas", text = "Build do Android 15 passou sem warnings no CI!", time = "18:50"),
                ChatMessage("t2", fromMe = true, text = "Excelente. Já subo os tokens M3 novos no PR.", time = "18:51", isRead = true)
            )
        ),
        ChatThread(
            id = "carlos",
            name = "Carlos Oliveira",
            avatar = avatarCarlos,
            online = true,
            category = ChatCategory.DIRECT,
            time = "16:45",
            unreadCount = 0,
            preview = "Beleza, combinado pra sexta.",
            lastFromMeRead = true,
            messages = listOf(
                ChatMessage("c1", fromMe = true, text = "Consegue revisar os ícones 24dp hoje?", time = "16:40", isRead = true),
                ChatMessage("c2", fromMe = false, text = "Beleza, combinado pra sexta. Já deixei tudo no Figma.", time = "16:45")
            )
        ),
        ChatThread(
            id = "galera",
            name = "Grupo da Galera",
            avatar = avatarGalera,
            online = false,
            category = ChatCategory.GROUP,
            membersLabel = "18 membros",
            time = "15:30",
            unreadCount = 5,
            preview = "Fernanda: Foto · Serra da Mantiqueira",
            messages = listOf(
                ChatMessage("g1", fromMe = false, senderName = "Fernanda", type = MessageType.PHOTO, text = "Nascer do sol na Serra da Mantiqueira", photoArt = ArtKind.MOUNTAIN, time = "15:28"),
                ChatMessage("g2", fromMe = false, senderName = "Ricardo", text = "Que vista absurda!", time = "15:30")
            )
        ),
        ChatThread(
            id = "viagens",
            name = "Android Design Canal",
            avatar = avatarCanal,
            online = false,
            category = ChatCategory.CHANNEL,
            membersLabel = "4,8 mil inscritos",
            time = "14:10",
            unreadCount = 0,
            preview = "Guia: Shared Element Transitions em Compose",
            lastFromMeRead = true,
            messages = listOf(
                ChatMessage("v1", fromMe = false, senderName = "Android Design Canal", text = "Guia completo: Shared Element Transitions + Predictive Back no Android 15.", time = "14:10")
            )
        ),
        ChatThread(
            id = "compras",
            name = "Entregas & Pedidos",
            avatar = avatarEntregas,
            online = false,
            category = ChatCategory.CHANNEL,
            membersLabel = "Canal oficial",
            time = "11:05",
            unreadCount = 0,
            preview = "Seu pedido #4821 saiu para entrega em SP.",
            lastFromMeRead = true,
            messages = listOf(
                ChatMessage("p1", fromMe = false, senderName = "Entregas", text = "Seu pedido #4821 saiu para entrega em São Paulo.", time = "11:05")
            )
        )
    )

    fun initialCalls(): List<CallRecord> = listOf(
        CallRecord("cl1", "Ana Souza", avatarAna, CallDirection.INCOMING, CallMediaType.VIDEO, "Hoje, 18:14", "12m 40s"),
        CallRecord("cl2", "Carlos Oliveira", avatarCarlos, CallDirection.MISSED, CallMediaType.VOICE, "Hoje, 15:02", "Não atendida"),
        CallRecord("cl3", "Família Silva", avatarFamilia, CallDirection.OUTGOING, CallMediaType.VIDEO, "Ontem, 21:30", "28m 15s"),
        CallRecord("cl4", "Juliana Santos", avatarJuliana, CallDirection.MISSED, CallMediaType.VOICE, "Ontem, 14:48", "Não atendida"),
        CallRecord("cl5", "Ricardo Almeida", avatarRicardo, CallDirection.OUTGOING, CallMediaType.VOICE, "26 Dez, 10:15", "04m 19s")
    )

    fun initialContacts(): List<ContactPerson> = listOf(
        ContactPerson("ana", "Ana Souza", avatarAna, "Online agora", online = true, favorite = true, role = "Product Designer"),
        ContactPerson("carlos", "Carlos Oliveira", avatarCarlos, "Online agora", online = true, favorite = true, role = "Tech Lead"),
        ContactPerson("fernanda", "Fernanda Lima", avatarFernanda, "Visto às 16:45", online = false, favorite = false, role = "QA Engineer"),
        ContactPerson("juliana", "Juliana Santos", avatarJuliana, "Online agora", online = true, favorite = true, role = "UX Researcher"),
        ContactPerson("lucas", "Lucas Pereira", avatarLucas, "Visto às 14:20", online = false, favorite = false, role = "Android Engineer"),
        ContactPerson("ricardo", "Ricardo Almeida", avatarRicardo, "Visto às 17:30", online = false, favorite = false, role = "Backend Arch")
    )

    fun initialStories(): List<StoryItem> = listOf(
        StoryItem("st1", "Ana Souza", avatarAna, "Há 12 min", "Testando o Lights Out OLED no Pixel 9 Pro — contraste cirúrgico.", ArtKind.STUDIO, seen = false),
        StoryItem("st2", "Fernanda Lima", avatarFernanda, "Há 48 min", "Nascer do sol na Serra da Mantiqueira hoje cedo.", ArtKind.MOUNTAIN, seen = false),
        StoryItem("st3", "Carlos Oliveira", avatarCarlos, "Há 2h", "Final de tarde em São Paulo depois da sprint.", ArtKind.SUNSET, seen = false),
        StoryItem("st4", "Lucas Pereira", avatarLucas, "Há 5h", "Noite de build verde no Android 15.", ArtKind.NIGHT, seen = true)
    )

    fun initialGroups(): Map<String, GroupDetail> = mapOf(
        "familia" to GroupDetail(
            id = "familia",
            name = "Família Silva",
            avatar = avatarFamilia,
            description = "Almoços de domingo, viagens e recados rápidos da família.",
            inviteLink = "novachat.app/g/familia-silva",
            members = listOf(
                GroupMember("mota", "Mota Play (Você)", avatarMota, isAdmin = true, online = true),
                GroupMember("ana", "Ana Souza", avatarAna, isAdmin = true, online = true),
                GroupMember("mae", "Mãe (Cláudia)", avatarEntregas, isAdmin = false, online = true),
                GroupMember("marcos", "Tio Marcos", avatarCarlos, isAdmin = false, online = false),
                GroupMember("fernanda", "Fernanda Lima", avatarFernanda, isAdmin = false, online = false)
            )
        ),
        "trabalho" to GroupDetail(
            id = "trabalho",
            name = "Amigos do Trabalho",
            avatar = avatarTrabalho,
            description = "Alinhamentos de Android, Design System e releases semanais.",
            inviteLink = "novachat.app/g/android-squad",
            members = listOf(
                GroupMember("mota", "Mota Play (Você)", avatarMota, isAdmin = true, online = true),
                GroupMember("lucas", "Lucas Pereira", avatarLucas, isAdmin = true, online = false),
                GroupMember("carlos", "Carlos Oliveira", avatarCarlos, isAdmin = false, online = true),
                GroupMember("juliana", "Juliana Santos", avatarJuliana, isAdmin = false, online = true)
            )
        ),
        "galera" to GroupDetail(
            id = "galera",
            name = "Grupo da Galera",
            avatar = avatarGalera,
            description = "Trilhas, café e rolês de fim de semana.",
            inviteLink = "novachat.app/g/galera-sp",
            members = listOf(
                GroupMember("mota", "Mota Play (Você)", avatarMota, isAdmin = true, online = true),
                GroupMember("fernanda", "Fernanda Lima", avatarFernanda, isAdmin = false, online = false),
                GroupMember("ricardo", "Ricardo Almeida", avatarRicardo, isAdmin = false, online = false)
            )
        )
    )

    fun initialPhotos(): List<MediaPhoto> = listOf(
        MediaPhoto("ph1", "Esta semana", "Horizonte Atlântico", "28 Dez · 18:12", ArtKind.SUNSET),
        MediaPhoto("ph2", "Esta semana", "Picos da Mantiqueira", "27 Dez · 07:40", ArtKind.MOUNTAIN),
        MediaPhoto("ph3", "Esta semana", "Arquitetura Paulista", "26 Dez · 16:05", ArtKind.CITY),
        MediaPhoto("ph4", "Novembro 2026", "Lago Alpino", "19 Nov · 11:22", ArtKind.LAKE),
        MediaPhoto("ph5", "Novembro 2026", "Estúdio Minimal", "14 Nov · 19:50", ArtKind.STUDIO),
        MediaPhoto("ph6", "Novembro 2026", "Noite Urbana", "08 Nov · 22:15", ArtKind.NIGHT)
    )

    fun initialVideos(): List<MediaVideo> = listOf(
        MediaVideo("vd1", "Demo Motion Compose.mp4", "0:42", "28 Dez", ArtKind.STUDIO),
        MediaVideo("vd2", "Timelapse Paulista.mp4", "1:18", "24 Dez", ArtKind.CITY),
        MediaVideo("vd3", "Trilha na Serra.mp4", "2:05", "15 Nov", ArtKind.MOUNTAIN)
    )

    fun initialDocs(): List<MediaDocument> = listOf(
        MediaDocument("dc1", "PDF", "NovaChat_DesignSystem_v2.pdf", "4,2 MB", "28 Dez"),
        MediaDocument("dc2", "KT", "NovaThemeTokens.kt", "18 KB", "27 Dez"),
        MediaDocument("dc3", "FIG", "Flagship_Components_M3.fig", "12,8 MB", "21 Dez"),
        MediaDocument("dc4", "APK", "novachat-release-2.0.apk", "24,6 MB", "19 Dez")
    )

    fun initialLinks(): List<SharedLink> = listOf(
        SharedLink("lk1", "Material 3 Expressive · Android Developers", "developer.android.com/compose", "Android Design Canal", "Hoje"),
        SharedLink("lk2", "Shared Element Transitions em Compose 1.8", "kotlinlang.org/docs/compose", "Amigos do Trabalho", "Ontem"),
        SharedLink("lk3", "Roteiro Serra da Mantiqueira — Mirantes", "maps.app.goo.gl/mantiqueira", "Grupo da Galera", "26 Dez")
    )
}
