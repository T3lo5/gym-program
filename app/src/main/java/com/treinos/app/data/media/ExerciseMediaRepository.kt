package com.treinos.app.data.media

import android.content.Context
import com.treinos.app.data.prefs.AppPreferences
import com.treinos.app.data.remote.BackendClient
import com.treinos.app.data.remote.CatalogResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ExerciseMedia(
    val id: String,
    val name: String,
    val primaryMuscles: List<String>,
    val equipment: String,
    val instructions: List<String>,
    val imageUrl: String?,
    // H3-36: tradução PT aditiva do catálogo. Null = sem tradução — o app
    // usa o EN canônico (nunca inventar).
    val namePt: String? = null,
    val instructionsPt: List<String>? = null,
    /** Frames de execução (1..N). Quando >1, o detalhe anima como demo. */
    val imageUrls: List<String> = emptyList(),
    /** Dicas de execução (catálogo). Vazio quando a fonte não traz. */
    val cues: List<String> = emptyList(),
    /** Erros comuns (catálogo). Vazio quando a fonte não traz. */
    val mistakes: List<String> = emptyList(),
    /** Dicas/erros em PT (catálogo). Vazio quando não há tradução. */
    val cuesPt: List<String> = emptyList(),
    val mistakesPt: List<String> = emptyList(),
) {
    val frames: List<String>
        get() = imageUrls.ifEmpty { listOfNotNull(imageUrl) }
}

/** Idiomas de conteúdo (H3-36); a preferência do app defaulta "pt". */
const val LANGUAGE_CONTENT_PT = "pt"

/**
 * H3-36: conteúdo no idioma pedido. "pt" usa `namePt`/`instructionsPt`
 * quando existem; tradução ausente/vazia cai para o EN canônico — campo a
 * campo, porque o fork pode trazer nome sem passos. Pura: testável em JVM.
 */
fun ExerciseMedia.resolvedFor(language: String?): ExerciseMedia {
    val base = if (language != LANGUAGE_CONTENT_PT) this else {
        val ptName = namePt?.takeIf { it.isNotBlank() }
        val ptInstructions = instructionsPt?.takeIf { it.isNotEmpty() }
        val ptCues = cuesPt?.takeIf { it.isNotEmpty() }
        val ptMistakes = mistakesPt?.takeIf { it.isNotEmpty() }
        if (ptName == null && ptInstructions == null && ptCues == null && ptMistakes == null) this
        else copy(
            name = ptName ?: name,
            instructions = ptInstructions ?: instructions,
            cues = ptCues ?: cues,
            mistakes = ptMistakes ?: mistakes,
        )
    }
    return base.withFallbacks()
}

internal fun ExerciseMedia.withFallbacks(): ExerciseMedia {
    if (cues.isNotEmpty() && mistakes.isNotEmpty()) return this
    val fb = fallbackCuesAndMistakes(this)
    return copy(
        cues = cues.ifEmpty { fb.first },
        mistakes = mistakes.ifEmpty { fb.second },
    )
}

internal fun fallbackCuesAndMistakes(media: ExerciseMedia): Pair<List<String>, List<String>> {
    val name = media.name.lowercase()
    val muscles = media.primaryMuscles.map { it.lowercase() }
    val eq = (media.equipment ?: "").lowercase()
    val isMachine = eq.contains("machine") || eq.contains("máquina") || eq.contains("maquina") ||
        eq.contains("cable") || eq.contains("cabo") || eq.contains("polia") || eq.contains("lever")
    val isBody = eq.contains("body") || eq.contains("peso do corpo") || eq == "other" || eq.isBlank()
    val cues = mutableListOf<String>()
    val mistakes = mutableListOf<String>()
    fun add(c: String, m: String) { if (c !in cues) cues.add(c); if (m !in mistakes) mistakes.add(m) }

    add("Controle a descida e mantenha tensão no músculo-alvo.", "Usar impulso/balanço pra tirar carga do músculo.")
    add("Respire: solte o ar no esforço, inspire no retorno.", "Prender a respiração o movimento todo.")

    val core = muscles.any { it in listOf("abdominals","lower back") } ||
        listOf("crunch","abdom","plank","prancha","sit-up","sit up","twist","rollout","dead bug","hollow","woodchop").any { name.contains(it) }
    val lower = muscles.any { it in listOf("quadriceps","hamstrings","glutes","calves","adductors","abductors") } ||
        listOf("squat","agach","lunge","afundo","leg press","leg curl","leg extension","deadlift","terra","stiff","hip thrust","glute","panturr","calf","step up","step-up","hack squat").any { name.contains(it) }
    val pushUpper = muscles.any { it in listOf("chest","shoulders","triceps") } ||
        listOf("press","supino","push","fly","crucifixo","tricep","extensão de tríceps","kickback","dip","mergulho","develop","desenvolvimento","elevação lateral","lateral raise","pec deck","chest fly").any { name.contains(it) }
    val pullUpper = muscles.any { it in listOf("lats","middle back","traps","biceps","forearms") } ||
        listOf("row","remada","pull","pux","curl","rosca","chin","face pull","pulldown","pullover","lat ").any { name.contains(it) }

    when {
        listOf("squat","agach").any { name.contains(it) } -> {
            add("Joelhos acompanham a ponta do pé; peito aberto.", "Deixar joelhos colapsarem pra dentro.")
            add("Desça até amplitude confortável com calcanhar no chão.", "Tirar calcanhar do chão ou encurtar a amplitude.")
        }
        listOf("deadlift","terra","stiff","rdl","romanian").any { name.contains(it) } -> {
            add("Coluna neutra, barra perto do corpo.", "Arredondar a lombar.")
            add("Quadril manda o movimento; trave o core.", "Puxar com os braços em vez do quadril.")
        }
        listOf("bench","supino").any { name.contains(it) } -> {
            add("Escápulas retraídas e pés firmes no chão.", "Tirar os ombros do banco.")
            add("Cotovelos ~45° do tronco, punhos neutros.", "Abrir cotovelos a 90° forçando o ombro.")
        }
        listOf("row","remada").any { name.contains(it) } -> {
            add("Puxe o cotovelo pra trás, aperte a escápula.", "Encolher ombros e puxar com bíceps.")
            add("Tronco firme, sem roubar com lombar.", "Balançar o tronco pra subir a carga.")
        }
        listOf("overhead press","desenvolvimento","military press","shoulder press","arnold").any { name.contains(it) } -> {
            add("Core travado, costelas fechadas, glúteo ativo.", "Arquear a lombar pra empurrar.")
            add("Cotovelos sob a carga, trajetória perto do rosto.", "Abrir cotovelos demais pra trás.")
        }
        listOf("lateral raise","elevação lateral","elevação lateral","side lateral").any { name.contains(it) } -> {
            add("Cotovelos levemente flexionados, suba até a linha do ombro.", "Subir acima do ombro com trapézio dominando.")
            add("Controle na descida, sem balançar.", "Usar impulso do corpo.")
        }
        listOf("curl","rosca").any { name.contains(it) } -> {
            add("Cotovelos fixos ao lado do corpo.", "Balançar o corpo pra subir o peso.")
            add("Amplitude completa, sem soltar no topo.", "Cortar a amplitude.")
        }
        listOf("tricep","extensão","extensao","pushdown","skull","kickback").any { name.contains(it) } -> {
            add("Cotovelos firmes, só o antebraço mexe.", "Abrir cotovelos no esforço.")
            add("Estenda por completo sem travar com força.", "Encurtar o movimento.")
        }
        listOf("pull-up","pullup","chin-up","chinup","pulldown","puxada").any { name.contains(it) } -> {
            add("Depressa a escápula antes de puxar.", "Puxar só com bíceps e ombro elevado.")
            add("Peito em direção à barra, controle na subida.", "Usar balanço/kipping sem intenção.")
        }
        core -> {
            add("Lombar neutra, costelas pra baixo.", "Puxar o pescoço com as mãos.")
            add("Exale no esforço, mantenha o core ativo.", "Fazer rápido perdendo a contração.")
        }
        lower -> {
            add("Joelho alinhado com o pé, movimento controlado.", "Deixar o joelho cair pra dentro.")
            add("Amplitude completa sem dor articular.", "Usar carga que encurta a amplitude.")
        }
        pushUpper -> {
            add("Escápulas estáveis e ombros longe da orelha.", "Deixar ombro subir/avançar.")
            add("Controle na descida, amplitude confortável.", "Explodir sem controle e perder posição.")
        }
        pullUpper -> {
            add("Inicie pela escápula, termine com aperto nas costas.", "Encolher ombro e roubar com balanço.")
            add("Controle a volta, mantenha o tronco firme.", "Deixar o peso puxar seu ombro pra frente.")
        }
        else -> {
            add("Mantenha postura neutra e movimento controlado.", "Sacrificar técnica por carga.")
        }
    }
    if (isMachine) add("Ajuste o banco/apoio antes de carregar.", "Usar ajuste errado e forçar a articulação.")
    if (isBody && !isMachine) add("Use amplitude total que você controla.", "Cortar reps por pressa.")
    return cues.take(4) to mistakes.take(4)
}

@Serializable
private data class CachedCatalog(
    val fetchedAt: Long,
    val exercises: List<CachedExercise>,
)

@Serializable
private data class CachedExercise(
    val id: String,
    val name: String = "",
    val primaryMuscles: List<String> = emptyList(),
    val equipment: String = "",
    val instructions: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    // H3-36: cache guarda EN + PT; cache antigo sem os campos decodifica null.
    val namePt: String? = null,
    val instructionsPt: List<String>? = null,
    // Campos aditivos de execução (GymMane-like). Cache antigo sem eles = vazio.
    val cues: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val cuesPt: List<String> = emptyList(),
    val mistakesPt: List<String> = emptyList(),
)

/**
 * H3-44: formato do catálogo embarcado usado quando não há cache. Só os campos
 * necessários para listar e aplicar a troca de exercício; sem imagens nem
 * instruções (a mídia completa continua vindo do cache/backend).
 */
@Serializable
private data class SwapCatalogDto(
    val version: Int = 0,
    val exercises: List<SwapExerciseDto> = emptyList(),
)

@Serializable
private data class SwapExerciseDto(
    val id: String = "",
    val name: String = "",
    // Mídia completa no asset (bug relatado por usuário): sem instruções e
    // imagem no asset, o substituto da troca "Só hoje" abria o detalhe sem
    // descrição e sem imagem quando o catálogo do backend nunca foi baixado.
    // Campos aditivos: um asset antigo sem eles continua parseando (defaults).
    val namePt: String = "",
    val primaryMuscles: List<String> = emptyList(),
    val equipment: String = "",
    val instructions: List<String> = emptyList(),
    val instructionsPt: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    val cues: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val cuesPt: List<String> = emptyList(),
    val mistakesPt: List<String> = emptyList(),
)

class ExerciseMediaRepository(
    private val context: Context,
    private val backendClient: BackendClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val cacheFile = File(context.filesDir, "exercise_catalog_v1.json")
    private val ttlMillis = TimeUnit.DAYS.toMillis(7)
    private val maxCacheBytes = 5L * 1024 * 1024

    companion object {
        const val IMAGE_BASE_URL =
            "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"

        /** H3-44: catálogo compacto embarcado, usado quando não há cache. */
        const val BUNDLED_ASSET = "exercise_swap_catalog.json"

        private val swapJson = Json { ignoreUnknownKeys = true }

        /**
         * H3-44: catálogo local sem rede. Cache vence; sem cache (ou cache
         * inválido/vazio), usa o asset embarcado. Pura o suficiente para testar
         * sem tocar no Android: recebe os dois mapas já lidos.
         */
        internal fun mergeLocal(
            cached: Map<String, ExerciseMedia>?,
            bundled: Map<String, ExerciseMedia>?,
        ): Map<String, ExerciseMedia> =
            cached?.takeIf { it.isNotEmpty() }
                ?: bundled?.takeIf { it.isNotEmpty() }
                ?: emptyMap()

        /**
         * H3-44: interpreta o JSON do asset embarcado. `version` diferente de 1
         * e JSON inválido devolvem mapa vazio (a UI mostra estado explícito em
         * vez de quebrar). Entradas sem id/nome são descartadas.
         */
        internal fun parseSwapCatalog(raw: String): Map<String, ExerciseMedia> {
            val dto = runCatching {
                swapJson.decodeFromString<SwapCatalogDto>(raw)
            }.getOrNull() ?: return emptyMap()
            if (dto.version != 1) return emptyMap()
            return dto.exercises.mapNotNull { exercise ->
                val id = exercise.id.trim()
                val name = exercise.name.trim()
                if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
                val frames = imageUrlsFor(exercise.images)
                id to ExerciseMedia(
                    id = id,
                    name = name,
                    namePt = exercise.namePt.takeIf { it.isNotBlank() },
                    primaryMuscles = exercise.primaryMuscles
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                    equipment = exercise.equipment.trim(),
                    instructions = exercise.instructions,
                    instructionsPt = exercise.instructionsPt.takeIf { it.isNotEmpty() },
                    imageUrl = frames.firstOrNull(),
                    imageUrls = frames,
                    cues = exercise.cues,
                    mistakes = exercise.mistakes,
                    cuesPt = exercise.cuesPt.takeIf { it.isNotEmpty() } ?: emptyList(),
                    mistakesPt = exercise.mistakesPt.takeIf { it.isNotEmpty() } ?: emptyList(),
                )
            }.toMap()
        }


        private fun encodeSegment(segment: String): String =
            URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

        /**
         * Decisão pura de qual catálogo usar (H3-24): dados frescos do backend
         * vencem; resposta vazia ou falha de rede mantém o cache existente; sem
         * nenhuma das duas, o mapa fica vazio e a mídia do plano cobre na UI.
         */
        private fun encodePath(path: String): String = path
            .split('/')
            .joinToString("/") { segment -> URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20") }

        internal fun imageUrlsFor(images: List<String>): List<String> = images
            .map { it.trim().replace("\\", "/") }
            .filter { it.isNotEmpty() }
            .map { path -> IMAGE_BASE_URL + encodePath(path) }

        internal fun imageUrlFor(images: List<String>): String? = imageUrlsFor(images).firstOrNull()

        internal fun mergeCatalog(
            cached: Map<String, ExerciseMedia>?,
            fetched: Map<String, ExerciseMedia>?,
        ): Map<String, ExerciseMedia> =
            fetched?.takeIf { it.isNotEmpty() } ?: cached ?: emptyMap()
    }

    /**
     * H3-44: catálogo local, sem rede. Usado pelo `AppViewModel` assim que o
     * processo começa para que a UI (inclusive o diálogo de troca) já tenha
     * substitutos antes de qualquer fetch.
     */
    suspend fun loadLocal(): Map<String, ExerciseMedia> = withContext(Dispatchers.IO) {
        localize(readLocalCatalog())
    }

    suspend fun load(forceRefresh: Boolean = false): Map<String, ExerciseMedia> =
        withContext(Dispatchers.IO) {
            val local = readLocalCatalog()
            // H3-44: cache-first. Cache expirado ainda é catálogo válido para
            // uso offline; o TTL só decide se vale buscar uma versão nova. Sem
            // cache/asset, `local` é vazio e o fetch abaixo tenta preencher.
            if (!forceRefresh && local.isNotEmpty() && !isExpired()) {
                return@withContext localize(local)
            }

            val fetched = runCatching { fetchFromBackend() }.getOrNull()
            // H3-24: resposta vazia do catálogo chega como `null` e nunca vira
            // cache — o mapa anterior permanece e um vazio não é gravado por
            // 7 dias envenenando a resolução de mídia.
            val merged = mergeCatalog(local, fetched)
            if (merged.isNotEmpty() && merged !== local) {
                writeCache(merged)
            }
            return@withContext localize(merged)
        }

    /**
     * H3-44: cache vence; na ausência dele, o asset embarcado garante
     * substitutos no primeiro uso offline.
     */
    private fun readLocalCatalog(): Map<String, ExerciseMedia> =
        mergeLocal(readCache(), readBundled())

    private fun readBundled(): Map<String, ExerciseMedia>? =
        runCatching {
            context.assets.open(BUNDLED_ASSET).bufferedReader().use { it.readText() }
        }.getOrNull()?.let(::parseSwapCatalog)?.takeIf { it.isNotEmpty() }

    private fun localize(map: Map<String, ExerciseMedia>): Map<String, ExerciseMedia> {
        // H3-36: o cache/merge guarda EN + PT; a resolução por idioma acontece
        // na saída, lendo a preferência do app (default "pt").
        val language = AppPreferences(context).language
        return map.mapValues { (_, media) -> media.resolvedFor(language) }
    }

    private suspend fun fetchFromBackend(): Map<String, ExerciseMedia>? {
        val response: CatalogResponseDto = backendClient.catalog()
        val exercises = response.exercises
        // Vazio não é um catálogo válido: devolve null para o `load` manter o
        // cache anterior em vez de substituí-lo (ou gravá-lo) por vazio.
        if (exercises.isEmpty()) return null
        return exercises.associate { exercise ->
            val frames = imageUrlsFor(exercise.images)
            exercise.id to ExerciseMedia(
                id = exercise.id,
                name = exercise.name,
                primaryMuscles = exercise.primaryMuscles,
                equipment = exercise.equipment,
                instructions = exercise.instructions,
                imageUrl = frames.firstOrNull(),
                imageUrls = frames,
                namePt = exercise.namePt,
                instructionsPt = exercise.instructionsPt,
                cues = exercise.cues,
                mistakes = exercise.mistakes,
                cuesPt = exercise.cuesPt ?: emptyList(),
                mistakesPt = exercise.mistakesPt ?: emptyList(),
            )
        }
    }

    private fun readCache(): Map<String, ExerciseMedia>? {
        if (!cacheFile.exists()) return null
        if (cacheFile.length() > maxCacheBytes) {
            return null
        }
        return runCatching {
            val raw = cacheFile.readText()
            val cached = json.decodeFromString<CachedCatalog>(raw)
            cached.exercises.associate { ex ->
                val frames = imageUrlsFor(ex.images)
                ex.id to ExerciseMedia(
                    id = ex.id,
                    name = ex.name,
                    primaryMuscles = ex.primaryMuscles,
                    equipment = ex.equipment,
                    instructions = ex.instructions,
                    imageUrl = frames.firstOrNull(),
                    imageUrls = frames,
                    namePt = ex.namePt,
                    instructionsPt = ex.instructionsPt,
                    cues = ex.cues,
                    mistakes = ex.mistakes,
                    cuesPt = ex.cuesPt,
                    mistakesPt = ex.mistakesPt,
                )
            }
        }.getOrNull()
    }

    private fun isExpired(): Boolean {
        if (!cacheFile.exists()) return true
        if (cacheFile.length() > maxCacheBytes) return true
        return runCatching {
            val raw = cacheFile.readText()
            val cached = json.decodeFromString<CachedCatalog>(raw)
            val age = System.currentTimeMillis() - cached.fetchedAt
            age > ttlMillis
        }.getOrElse { true }
    }

    private fun writeCache(map: Map<String, ExerciseMedia>) {
        runCatching {
            val exercises = map.values.map { media ->
                CachedExercise(
                    id = media.id,
                    name = media.name,
                    primaryMuscles = media.primaryMuscles,
                    equipment = media.equipment,
                    instructions = media.instructions,
                    images = rawImagePathsFromUrls(media.resolveImageUrls()),
                    // EN + PT vão juntos para o cache: trocar a preferência
                    // (H3-37) não exige refetch do backend.
                    namePt = media.namePt,
                    instructionsPt = media.instructionsPt,
                    cues = media.cues,
                    mistakes = media.mistakes,
                )
            }
            val cached = CachedCatalog(fetchedAt = System.currentTimeMillis(), exercises = exercises)
            // H3-44: gravação atômica — um leitor nunca vê um JSON pela metade
            // se o processo morrer (ou outra thread ler) durante o refresh.
            val temporary = File(cacheFile.path + ".tmp")
            temporary.writeText(json.encodeToString(CachedCatalog.serializer(), cached))
            if (!temporary.renameTo(cacheFile)) {
                cacheFile.writeText(temporary.readText())
                temporary.delete()
            }
        }
    }

    private fun imagesFromUrl(url: String?): List<String> =
        rawImagePathFromUrl(url)?.let { listOf(it) } ?: emptyList()
}


internal fun ExerciseMedia.resolveImageUrls(): List<String> =
    imageUrls.ifEmpty { imageUrl?.let { listOf(it) } ?: emptyList() }

internal fun rawImagePathsFromUrls(urls: List<String>): List<String> =
    urls.mapNotNull(::rawImagePathFromUrl)

/**
 * Reconstrói o path cru do catálogo a partir da URL absoluta (o inverso de
 * [imageUrlFor]). O plano guarda paths relativos separados por vírgula
 * (`WorkoutPlanExerciseEntity.images`) e a URL é remontada na leitura — gravar
 * a URL inteira quebraria a reconstrução (dupla codificação). null/blank ou
 * URL de outra origem = sem path. Pura: testável em JVM.
 */
internal fun rawImagePathFromUrl(url: String?): String? {
    if (url.isNullOrBlank()) return null
    if (!url.startsWith(ExerciseMediaRepository.IMAGE_BASE_URL)) return null
    val path = url.removePrefix(ExerciseMediaRepository.IMAGE_BASE_URL)
    // O cache guarda o path cru: [imageUrlFor] codifica a cada leitura, e
    // decodificar aqui evita dupla codificação (%20 viraria %2520).
    return path
        .split('/')
        .joinToString("/") { segment -> decodeSegment(segment) }
}

private fun decodeSegment(segment: String): String =
    runCatching { URLDecoder.decode(segment, Charsets.UTF_8.name()) }
        .getOrDefault(segment)

/**
 * H3-24: resolução determinística da mídia de um exercício.
 *
 * Catálogo primeiro (fonte preferencial: tem músculos, equipamento e as
 * instruções completas); sem entrada no catálogo, usa a mídia que veio no
 * plano e foi persistida no Room. Sem nenhuma das duas, retorna null — a UI
 * mantém o estado de hoje (letra + "Sem instruções disponíveis.").
 *
 * `planInstructions` chega com passos separados por '\n' e `planImages` com
 * paths relativos separados por ',', exatamente como [com.treinos.app.data.local.WorkoutPlanExerciseEntity] persiste.
 */
fun resolveExerciseMedia(
    catalog: Map<String, ExerciseMedia>,
    exerciseId: String,
    planName: String = "",
    planPrimaryMuscles: List<String> = emptyList(),
    planEquipment: String = "",
    planInstructions: String = "",
    planImages: String = "",
): ExerciseMedia? {
    val planInstructionSteps = planInstructions
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val planImagePaths = planImages
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val planImageUrl = ExerciseMediaRepository.imageUrlFor(planImagePaths)
    val catalogEntry = catalog[exerciseId]
    if (catalogEntry == null) {
        if (planInstructionSteps.isEmpty() && planImageUrl == null) return null
        return ExerciseMedia(
            id = exerciseId,
            name = planName.ifBlank { exerciseId },
            primaryMuscles = planPrimaryMuscles,
            equipment = planEquipment,
            instructions = planInstructionSteps,
            imageUrl = planImageUrl,
        )
    }
    // H3-45: o catálogo é a fonte preferencial, mas o asset offline só traz
    // nome/músculo/equipamento. Sem esta fusão, ele esconderia as instruções e
    // a imagem que vieram no plano (restauradas do backup, por exemplo).
    return catalogEntry.copy(
        name = catalogEntry.name.ifBlank { planName.ifBlank { exerciseId } },
        primaryMuscles = catalogEntry.primaryMuscles.ifEmpty { planPrimaryMuscles },
        equipment = catalogEntry.equipment.ifBlank { planEquipment },
        instructions = catalogEntry.instructions.ifEmpty { planInstructionSteps },
        imageUrl = catalogEntry.imageUrl?.takeIf { it.isNotBlank() } ?: planImageUrl,
    )
}
