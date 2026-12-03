package com.cadastro.colaborador.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class FolhaProducaoNulaIntegracaoTest extends IntegracaoBase {

    // CT018: quantidade produzida ausente gera adicional igual a zero.
    @Test
    void ct018_quantidadeProduzidaAusenteGeraAdicionalZero() throws Exception {
        String resposta = mvc.perform(post("/v1/colaborador/producao").contentType(JSON)
                        .content("{\"nome\":\"Sem quantidade\",\"matricula\":\"CT018\",\"salario\":2000,\"valorPagoPorUnidade\":12}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/v1/folha-de-pagamento/" + idDe(resposta)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"adicional\":0.00")))
                .andExpect(content().string(containsString("\"salarioFinal\":2000.00")));
    }

    // CT033: valor por unidade ausente gera adicional igual a zero.
    @Test
    void ct033_valorPagoPorUnidadeAusenteGeraAdicionalZero() throws Exception {
        String resposta = mvc.perform(post("/v1/colaborador/producao").contentType(JSON)
                        .content("{\"nome\":\"Sem valor unitário\",\"matricula\":\"CT033\",\"salario\":2000,\"quantidadeProduzida\":12}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/v1/folha-de-pagamento/" + idDe(resposta)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"adicional\":0.00")))
                .andExpect(content().string(containsString("\"salarioFinal\":2000.00")));
    }
}
