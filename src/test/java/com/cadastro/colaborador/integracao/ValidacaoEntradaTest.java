package com.cadastro.colaborador.integracao;

import com.cadastro.colaborador.repository.colaboradores.ColaboradorComissionadoRepository;
import com.cadastro.colaborador.repository.colaboradores.ColaboradorPadraoRepository;
import com.cadastro.colaborador.repository.colaboradores.ColaboradorProducaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

// CT002, CT003, CT004, CT007, CT026, CT027, CT030, CT031
@SpringBootTest
@Transactional
class ValidacaoEntradaTest extends IntegracaoBase {

    @Autowired private ColaboradorPadraoRepository padraoRepository;
    @Autowired private ColaboradorComissionadoRepository comissionadoRepository;
    @Autowired private ColaboradorProducaoRepository producaoRepository;

    private long totalGravados() {
        return padraoRepository.count() + comissionadoRepository.count() + producaoRepository.count();
    }

    private void esperaRejeicao(String url, String json, String campo) throws Exception {
        long antes = totalGravados();
        mvc.perform(post(url).contentType(JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString(campo)));
        assertEquals(antes, totalGravados(), "a entrada inválida não pode ser gravada");
    }

    @Test
    void ct002_salarioNegativoEhRejeitadoSemGravar() throws Exception {
        esperaRejeicao("/v1/colaborador",
                "{\"nome\":\"Teste\",\"matricula\":\"PAD002\",\"salario\":-100}", "salario");
    }

    @Test
    void ct003_nomeVazioEhRejeitadoSemGravar() throws Exception {
        esperaRejeicao("/v1/colaborador",
                "{\"nome\":\"\",\"matricula\":\"PAD003\",\"salario\":2000}", "nome");
    }

    @Test
    void ct004_salarioAusenteEhRejeitadoSemGravar() throws Exception {
        esperaRejeicao("/v1/colaborador",
                "{\"nome\":\"Teste\",\"matricula\":\"PAD004\"}", "salario");
    }

    // CT034: matrícula ausente é rejeitada.
    @Test
    void ct034_matriculaAusenteEhRejeitada() throws Exception {
        esperaRejeicao("/v1/colaborador",
                "{\"nome\":\"Sem matrícula\",\"salario\":2000}", "matricula");
    }

    // CT035: matrícula vazia ou composta somente por espaços é rejeitada.
    @Test
    void ct035_matriculaEmBrancoEhRejeitada() throws Exception {
        esperaRejeicao("/v1/colaborador",
                "{\"nome\":\"Matrícula em branco\",\"matricula\":\"   \",\"salario\":2000}", "matricula");
    }

    // CT036: matrícula é única em toda a hierarquia de colaboradores.
    @Test
    void ct036_matriculaDuplicadaNoMesmoTipoEhRejeitada() throws Exception {
        mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Existente\",\"matricula\":\"UNICA036\",\"salario\":2000}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Duplicada no mesmo tipo\",\"matricula\":\"UNICA036\",\"salario\":2000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ct036_matriculaDuplicadaEntreTiposEhRejeitada() throws Exception {
        mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Existente\",\"matricula\":\"UNICA036\",\"salario\":2000}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/v1/colaborador/producao").contentType(JSON)
                        .content("{\"nome\":\"Duplicada\",\"matricula\":\"UNICA036\",\"salario\":2000}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void matriculaDeveSerValidadaNaAtualizacaoERegistroPodeManteLa() throws Exception {
        String criado = mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Atualizável\",\"matricula\":\"ATUALIZA01\",\"salario\":2000}"))
                .andReturn().getResponse().getContentAsString();
        String id = idDe(criado);
        mvc.perform(put("/v1/colaborador/" + id).contentType(JSON)
                        .content("{\"nome\":\"Atualizado\",\"matricula\":\"ATUALIZA01\",\"salario\":2100}"))
                .andExpect(status().isOk());
        mvc.perform(put("/v1/colaborador/" + id).contentType(JSON)
                        .content("{\"nome\":\"Inválido\",\"matricula\":\"  \",\"salario\":2100}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("matricula")));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void atualizacaoComMatriculaDeOutroColaboradorEhRejeitada() throws Exception {
        String sufixo = java.util.UUID.randomUUID().toString().substring(0, 8);
        String matriculaPrimeiro = "ATUALIZA02" + sufixo;
        String matriculaSegundo = "ATUALIZA03" + sufixo;
        String primeiro = mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Primeiro\",\"matricula\":\"" + matriculaPrimeiro + "\",\"salario\":2000}"))
                .andReturn().getResponse().getContentAsString();
        String segundo = mvc.perform(post("/v1/colaborador").contentType(JSON)
                        .content("{\"nome\":\"Segundo\",\"matricula\":\"" + matriculaSegundo + "\",\"salario\":2000}"))
                .andReturn().getResponse().getContentAsString();
        try {
            mvc.perform(put("/v1/colaborador/" + idDe(segundo)).contentType(JSON)
                            .content("{\"nome\":\"Segundo\",\"matricula\":\"" + matriculaPrimeiro + "\",\"salario\":2000}"))
                    .andExpect(status().isBadRequest());
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                            "/v1/colaborador/" + idDe(segundo)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(matriculaSegundo)));
        } finally {
            mvc.perform(delete("/v1/colaborador/" + idDe(segundo)));
            mvc.perform(delete("/v1/colaborador/" + idDe(primeiro)));
        }
    }

    @Test
    void ct007_comissionadoSemValorDeVendasEhRejeitado() throws Exception {
        esperaRejeicao("/v1/colaborador/comissionado",
                "{\"nome\":\"Teste\",\"matricula\":\"COM003\",\"salario\":3000,\"percentualDeComissao\":10}",
                "valorDasVendas");
    }

    @Test
    void ct026_vendasNegativasSaoRejeitadas() throws Exception {
        esperaRejeicao("/v1/colaborador/comissionado",
                "{\"nome\":\"Vendas Negativas\",\"matricula\":\"COM006\",\"salario\":2000,\"valorDasVendas\":-100,\"percentualDeComissao\":10}",
                "valorDasVendas");
    }

    @Test
    void ct027_percentualNegativoEhRejeitado() throws Exception {
        esperaRejeicao("/v1/colaborador/comissionado",
                "{\"nome\":\"Percentual Negativo\",\"matricula\":\"COM007\",\"salario\":2000,\"valorDasVendas\":5000,\"percentualDeComissao\":-5}",
                "percentualDeComissao");
    }

    @Test
    void ct030_quantidadeNegativaEhRejeitada() throws Exception {
        esperaRejeicao("/v1/colaborador/producao",
                "{\"nome\":\"Quantidade Negativa\",\"matricula\":\"PRD005\",\"salario\":2500,\"quantidadeProduzida\":-1,\"valorPagoPorUnidade\":10}",
                "quantidadeProduzida");
    }

    @Test
    void ct031_valorPorUnidadeNegativoEhRejeitado() throws Exception {
        esperaRejeicao("/v1/colaborador/producao",
                "{\"nome\":\"Valor Negativo\",\"matricula\":\"PRD006\",\"salario\":2500,\"quantidadeProduzida\":10,\"valorPagoPorUnidade\":-10}",
                "valorPagoPorUnidade");
    }
}
