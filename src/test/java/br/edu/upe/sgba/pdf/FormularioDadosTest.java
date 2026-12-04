package br.edu.upe.sgba.pdf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.edu.upe.sgba.entity.Aluno;
import br.edu.upe.sgba.entity.Edital;
import br.edu.upe.sgba.entity.PerguntaEdital;
import br.edu.upe.sgba.entity.ProgramaBolsa;
import br.edu.upe.sgba.entity.RespostaSubmissao;
import br.edu.upe.sgba.entity.Submissao;
import br.edu.upe.sgba.entity.Usuario;
import br.edu.upe.sgba.entity.enums.StatusSubmissao;

/**
 * Issue #19 — montagem dos dados consolidados do formulário a partir da
 * Submissao + Aluno (perfil) + RespostaSubmissao: ordem de ordemExibicao e
 * mapeamento dos campos (incluindo o snapshot RN09, campos *_Momento).
 */
class FormularioDadosTest {

    /** Monta em memória uma submissão completa (aluno, edital, orientador, respostas) para o teste. */
    private Submissao submissaoCompleta() {
        Usuario aluno = new Usuario();
        aluno.setId(7L);
        aluno.setNome("Maria da Conceição Silva");
        aluno.setEmail("maria.conceicao@upe.br");

        Usuario orientador = new Usuario();
        orientador.setId(9L);
        orientador.setNome("Dr. Pedro Oliveira");

        ProgramaBolsa programa = new ProgramaBolsa();
        programa.setTitulo("Bolsa de Iniciação Científica");

        Edital edital = new Edital();
        edital.setNumeroEdital("T2026-01");
        edital.setAno((short) 2026);
        edital.setPrograma(programa);

        Submissao s = new Submissao();
        s.setId(3L);
        s.setProtocolo("#2026-0001");
        s.setStatus(StatusSubmissao.RECEBIDA);
        s.setTituloProjeto("Jardins verticais e microclima");
        s.setProjetoResumo("Estudo do microclima urbano.");
        s.setPlanoTrabalho("Revisão, medições e artigo.");
        s.setDataEnvio(LocalDateTime.of(2026, 3, 10, 14, 30));
        s.setAluno(aluno);
        s.setEdital(edital);
        s.setOrientador(orientador);
        s.setCursoMomento("Sistemas de Informação");
        s.setPeriodoMomento((short) 6);
        s.setCraMomento(new BigDecimal("8.50"));
        s.setUnidadeMomento("UPE Campus Garanhuns");
        return s;
    }

    /** As respostas são ordenadas pela ordem de exibição da pergunta. */
    @Test
    void ordenaRespostasPorOrdemExibicao() {
        Submissao s = submissaoCompleta();

        PerguntaEdital perguntaB = new PerguntaEdital();
        perguntaB.setId(2L);
        perguntaB.setEnunciado("Por que escolheu o tema B?");
        perguntaB.setOrdemExibicao((short) 2);

        PerguntaEdital perguntaA = new PerguntaEdital();
        perguntaA.setId(1L);
        perguntaA.setEnunciado("Por que escolheu o tema A?");
        perguntaA.setOrdemExibicao((short) 1);

        RespostaSubmissao respostaB = new RespostaSubmissao();
        respostaB.setPergunta(perguntaB);
        respostaB.setRespostaTexto("Resposta B");

        RespostaSubmissao respostaA = new RespostaSubmissao();
        respostaA.setPergunta(perguntaA);
        respostaA.setRespostaTexto("Resposta A");

        FormularioDados dados = FormularioDados.de(s, null, List.of(respostaB, respostaA));

        assertEquals(2, dados.respostas().size());
        assertEquals("Por que escolheu o tema A?", dados.respostas().get(0).enunciado());
        assertEquals("Resposta A", dados.respostas().get(0).respostaTexto());
        assertEquals("Por que escolheu o tema B?", dados.respostas().get(1).enunciado());
        assertEquals("Resposta B", dados.respostas().get(1).respostaTexto());
    }

    /** Os campos da submissão são copiados corretamente para os dados do formulário. */
    @Test
    void mapeiaCamposDaSubmissao() {
        Submissao s = submissaoCompleta();
        Aluno perfil = new Aluno();
        perfil.setMatricula("21260000AA");

        FormularioDados dados = FormularioDados.de(s, perfil, List.of());

        assertEquals("#2026-0001", dados.protocolo());
        assertEquals(StatusSubmissao.RECEBIDA, dados.status());
        assertEquals("Jardins verticais e microclima", dados.tituloProjeto());
        assertEquals("Estudo do microclima urbano.", dados.projetoResumo());
        assertEquals("Revisão, medições e artigo.", dados.planoTrabalho());
        assertEquals(LocalDateTime.of(2026, 3, 10, 14, 30), dados.dataEnvio());
        assertEquals("Maria da Conceição Silva", dados.alunoNome());
        assertEquals("maria.conceicao@upe.br", dados.alunoEmail());
        assertEquals("21260000AA", dados.alunoMatricula());
        assertEquals("Sistemas de Informação", dados.cursoMomento());
        assertEquals(Short.valueOf((short) 6), dados.periodoMomento());
        assertEquals(new BigDecimal("8.50"), dados.craMomento());
        assertEquals("UPE Campus Garanhuns", dados.unidadeMomento());
        assertEquals("T2026-01", dados.editalNumero());
        assertEquals(Short.valueOf((short) 2026), dados.editalAno());
        assertEquals("Bolsa de Iniciação Científica", dados.programaTitulo());
        assertEquals("Dr. Pedro Oliveira", dados.orientadorNome());
        assertTrue(dados.respostas().isEmpty());
    }

    /** Aceita submissão sem perfil de aluno e sem orientador, sem NullPointerException. */
    @Test
    void aceitaPerfilEOrientadorNulos() {
        Submissao s = submissaoCompleta();
        s.setOrientador(null);

        FormularioDados dados = FormularioDados.de(s, null, List.of());

        assertNull(dados.alunoMatricula());
        assertNull(dados.orientadorNome());
    }
}
