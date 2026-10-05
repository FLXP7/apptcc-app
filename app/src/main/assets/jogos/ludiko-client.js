/**
 * =======================================================
 * LUDIKO CLIENT SDK — Integração Web com MongoDB Atlas
 * =======================================================
 * Suporte completo a filtros por Séries (1º, 2º e 3º Ano),
 * Categorias, Busca e Envio de Resultados de Jogos.
 */

const LudikoAPI = {
  baseURL: window.LUDIKO_API_URL || 'http://localhost:3000/api',

  // Configuração da criança ativa
  config: {
    criancaId: localStorage.getItem('ludiko_crianca_id') || null,
    anoEscolar: localStorage.getItem('ludiko_ano_escolar') || '1ano'
  },

  /**
   * Define o ID da criança que está jogando
   */
  setChildId(id) {
    this.config.criancaId = id;
    localStorage.setItem('ludiko_crianca_id', id);
  },

  /**
   * Define o ano escolar selecionado (ex: '1ano', '2ano', '3ano')
   */
  setAnoEscolar(ano) {
    this.config.anoEscolar = ano;
    localStorage.setItem('ludiko_ano_escolar', ano);
  },

  /**
   * Lista todas as séries disponíveis com resumo e contagens
   */
  async listarSeries() {
    try {
      const response = await fetch(`${this.baseURL}/jogos/series`);
      const resJson = await response.json();
      return resJson.success ? resJson.data : [];
    } catch (err) {
      console.warn('🎮 [Ludiko API] Erro ao listar séries:', err.message);
      return [];
    }
  },

  /**
   * Filtra jogos com múltiplos parâmetros (ano, categoria, tipo, busca)
   */
  async filtrarJogos({ ano = null, categoria = null, tipo = null, busca = null } = {}) {
    try {
      const params = new URLSearchParams();
      if (ano) params.append('ano', ano);
      if (categoria) params.append('categoria', categoria);
      if (tipo) params.append('tipo', tipo);
      if (busca) params.append('busca', busca);

      const url = `${this.baseURL}/jogos${params.toString() ? '?' + params.toString() : ''}`;
      const response = await fetch(url);
      const resJson = await response.json();
      return resJson.success ? resJson.data : [];
    } catch (err) {
      console.warn('🎮 [Ludiko API] Erro ao filtrar jogos:', err.message);
      return [];
    }
  },

  /**
   * Lista os jogos de uma série agrupados por matéria
   */
  async listarJogosPorAno(ano = '1ano', categoria = null) {
    try {
      const url = `${this.baseURL}/jogos/ano/${ano}${categoria ? '?categoria=' + categoria : ''}`;
      const response = await fetch(url);
      const resJson = await response.json();
      return resJson.success ? resJson.data : [];
    } catch (err) {
      console.warn('🎮 [Ludiko API] Erro ao listar jogos do ano:', err.message);
      return [];
    }
  },

  /**
   * Carrega os desafios e dados do jogo cadastrados no MongoDB
   */
  async obterDesafios(slugJogo) {
    try {
      const response = await fetch(`${this.baseURL}/jogos/detalhe/${slugJogo}`);
      const resJson = await response.json();
      return resJson.success ? resJson.data : null;
    } catch (err) {
      console.warn('🎮 [Ludiko API] Erro ao buscar desafios do banco:', err.message);
      return null;
    }
  },

  /**
   * Registra a conclusão de uma partida ou desafio
   */
  async registrarPartida({
    slugJogo,
    nomeJogo,
    categoriaSlug,
    pontosGanhos = 10,
    acertos = 1,
    erros = 0,
    vidasRestantes = 3,
    tempoSegundos = 30,
    concluido = true,
    detalhes = {}
  }) {
    try {
      const response = await fetch(`${this.baseURL}/jogos/registrar-partida`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          crianca_id: this.config.criancaId,
          slug_jogo: slugJogo,
          nome_jogo: nomeJogo,
          categoria_slug: categoriaSlug,
          pontos_ganhos: pontosGanhos,
          acertos: acertos,
          erros: erros,
          vidas_restantes: vidasRestantes,
          tempo_segundos: tempoSegundos,
          concluido: concluido,
          detalhes: detalhes
        })
      });

      const resJson = await response.json();
      if (resJson.success) {
        console.log(`🎮 [Ludiko API] Progresso salvo! Pontos da criança: ${resJson.data?.crianca?.total_pontos}`);
      }
      return resJson;
    } catch (err) {
      console.warn('🎮 [Ludiko API] Modo offline / Servidor backend não alcançado.', err.message);
      return null;
    }
  }
};

// Exporta globalmente para o navegador
window.LudikoAPI = LudikoAPI;
