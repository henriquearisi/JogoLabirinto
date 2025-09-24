import kotlin.system.measureTimeMillis
import kotlin.concurrent.thread

// Singleton para criar mapas
object MapaFactory {
    private val mapas = listOf(
        """
        ############
        #S        E#
        #          #
        #          #
        #          #
        #          #
        #          #
        #          #
        #          #
        #          #
        ############
        """.trimIndent(),

        """
        ############
        #S#       E#
        # # ########
        # #        #
        # ######## #
        # #        #
        # # ########
        # #        #
        # ######## #
        #          #
        ############
        """.trimIndent(),

        """
        ############
        #S#       E#
        # # ####### #
        # # #     # #
        # # # ### # #
        # # #   # # #
        # # ### # # #
        # #     # # #
        # ####### # #
        #          #
        ############
        """.trimIndent(),

        """
        ############
        #S         #
        # ##########
        # #       ##
        # # ##### ##
        # # #   # ##
        # # # # # ##
        # #   # # ##
        # ##### # ##
        #       # E#
        ############
        """.trimIndent()
    )

    private var indiceAtual = 0

    fun getProximoMapa(): Array<CharArray>? {
        if (indiceAtual >= mapas.size) return null
        val mapaString = mapas[indiceAtual]
        indiceAtual++
        return mapaString.lines().map { it.toCharArray() }.toTypedArray()
    }

    fun getNumeroTotalMapas(): Int = mapas.size
    fun getMapaAtual(): Int = indiceAtual
    fun reiniciar() { indiceAtual = 0 }
}

// Classe principal do jogo
class JogoLabirinto {
    private var mapaAtual: Array<CharArray>? = null
    private var posicaoJogador: Pair<Int, Int> = Pair(0, 0)
    private var tempoInicio: Long = 0
    private var threadTempo: Thread? = null
    private var tempoDecorrido: Long = 0
    private var executando = false

    fun iniciarJogo() {
        println("=== JOGO DE LABIRINTO ===")
        println("Use W (cima), S (baixo), A (esquerda), D (direita) para navegar")
        println("Símbolos: S (início), E (saída), # (parede), P (você)")
        println("Comandos: Q (sair), R (reiniciar mapa), M (mostrar dica)")
        println()

        carregarProximoMapa()
        iniciarContagemTempo()
        executando = true

        while (executando && mapaAtual != null) {
            exibirMapaComLegenda()
            processarInput()

            if (verificarVitoria()) {
                if (!avancarParaProximoMapa()) {
                    finalizarJogo(vitoria = true)
                    break
                }
            }
        }
    }

    private fun carregarProximoMapa() {
        mapaAtual = MapaFactory.getProximoMapa()
        if (mapaAtual != null) {
            encontrarPosicaoInicial()
            println("=== MAPA ${MapaFactory.getMapaAtual()}/${MapaFactory.getNumeroTotalMapas()} ===")
        }
    }

    private fun encontrarPosicaoInicial() {
        mapaAtual?.forEachIndexed { i, linha ->
            linha.forEachIndexed { j, celula ->
                if (celula == 'S') {
                    posicaoJogador = Pair(i, j)
                }
            }
        }
    }

    private fun exibirMapaComLegenda() {
        val mapa = mapaAtual ?: return

        println("┌${"─".repeat(mapa[0].size * 2)}┐")

        // Criar cópia do mapa para exibição
        val mapaExibicao = mapa.map { it.copyOf() }.toTypedArray()

        // Marcar posição do jogador
        val (x, y) = posicaoJogador
        if (mapaExibicao[x][y] != 'S' && mapaExibicao[x][y] != 'E') {
            mapaExibicao[x][y] = 'P'
        }

        // Exibir mapa com bordas visíveis
        mapaExibicao.forEachIndexed { index, linha ->
            print("│")
            linha.forEach { celula ->
                when (celula) {
                    '#' -> print("██")  // Parede
                    'S' -> print("🚪")  // Início
                    'E' -> print("🎯")  // Saída
                    'P' -> print("😊")  // Jogador
                    '.' -> print("··")  // Caminho percorrido
                    else -> print("  ") // Espaço vazio
                }
            }
            println("│")
        }

        println("└${"─".repeat(mapa[0].size * 2)}┘")

        // Legenda
        println("\nLEGENDA:")
        println("😊 = VOCÊ | 🚪 = INÍCIO | 🎯 = SAÍDA | ██ = PAREDE | ·· = CAMINHO PERCORRIDO")
        println("Tempo: ${tempoDecorrido / 1000} segundos")
        println("Mapa: ${MapaFactory.getMapaAtual()}/${MapaFactory.getNumeroTotalMapas()}")
        println()
    }

    private fun processarInput() {
        print("Digite W/A/S/D para mover, M para dica, R para reiniciar, Q para sair: ")
        val input = readLine()?.uppercase() ?: ""

        when (input) {
            "W" -> moverJogador(-1, 0)
            "S" -> moverJogador(1, 0)
            "A" -> moverJogador(0, -1)
            "D" -> moverJogador(0, 1)
            "M" -> mostrarDica()
            "R" -> reiniciarMapaAtual()
            "Q" -> finalizarJogo(vitoria = false)
            else -> println("Comando inválido! Use W, A, S, D, M, R ou Q.")
        }
    }

    private fun moverJogador(dx: Int, dy: Int) {
        val (x, y) = posicaoJogador
        val novoX = x + dx
        val novoY = y + dy

        val mapa = mapaAtual ?: return

        // Verificar se a nova posição é válida
        if (novoX in mapa.indices && novoY in mapa[0].indices) {
            when (mapa[novoX][novoY]) {
                ' ', '.', 'E' -> {
                    // Marcar posição anterior (exceto se for início)
                    if (mapa[x][y] != 'S') {
                        mapa[x][y] = '.'
                    }
                    posicaoJogador = Pair(novoX, novoY)
                }
                '#' -> println("💥 Não pode atravessar paredes!")
                else -> println("Movimento inválido!")
            }
        } else {
            println("💥 Movimento fora dos limites do mapa!")
        }
    }

    private fun mostrarDica() {
        println("\n💡 DICA:")
        println("- Siga sempre em direção ao 🎯 (saída)")
        println("- Use as paredes ██ como referência")
        println("- Marque seu caminho com ·· para não se perder")
        println("- O mapa ${MapaFactory.getMapaAtual()} tem saída no canto direito\n")
    }

    private fun reiniciarMapaAtual() {
        println("🔄 Reiniciando mapa atual...")
        MapaFactory.reiniciar()
        for (i in 1 until MapaFactory.getMapaAtual()) {
            MapaFactory.getProximoMapa()
        }
        carregarProximoMapa()
    }

    private fun verificarVitoria(): Boolean {
        val (x, y) = posicaoJogador
        return mapaAtual?.get(x)?.get(y) == 'E'
    }

    private fun avancarParaProximoMapa(): Boolean {
        println("🎉 Parabéns! Você encontrou a saída!")
        Thread.sleep(2000) // Pequena pausa para comemorar

        val proximoMapa = MapaFactory.getProximoMapa()
        if (proximoMapa != null) {
            mapaAtual = proximoMapa
            encontrarPosicaoInicial()
            println("\n" + "=".repeat(50))
            println("=== MAPA ${MapaFactory.getMapaAtual()}/${MapaFactory.getNumeroTotalMapas()} ===")
            println("=".repeat(50))
            return true
        }
        return false
    }

    private fun iniciarContagemTempo() {
        tempoInicio = System.currentTimeMillis()

        threadTempo = thread(start = true) {
            try {
                while (executando) {
                    tempoDecorrido = System.currentTimeMillis() - tempoInicio
                    Thread.sleep(100)
                }
            } catch (e: InterruptedException) {
                // Thread interrompida normalmente - ignora o aviso
                println("⏱️ Contagem de tempo finalizada")
            }
        }
    }

    private fun finalizarJogo(vitoria: Boolean) {
        executando = false
        threadTempo?.interrupt()

        if (vitoria) {
            val tempoTotal = System.currentTimeMillis() - tempoInicio
            println("\n" + "🎉".repeat(20))
            println("🎉 PARABÉNS! VOCÊ VENCEU TODOS OS LABIRINTOS! 🎉")
            println("🏆 Tempo total: ${tempoTotal / 1000} segundos")
            println("🎉".repeat(20))
        } else {
            println("👋 Jogo finalizado. Até a próxima!")
        }
    }
}

// Função main para executar o jogo
fun main() {
    println("Bem-vindo ao Jogo de Labirinto!")
    println("Preparando o jogo...")

    val jogo = JogoLabirinto()
    jogo.iniciarJogo()

    println("\nObrigado por jogar! 🎮")
}