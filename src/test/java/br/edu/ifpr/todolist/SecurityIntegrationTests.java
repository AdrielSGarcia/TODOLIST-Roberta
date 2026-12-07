package br.edu.ifpr.todolist;

import br.edu.ifpr.todolist.model.Tarefa;
import br.edu.ifpr.todolist.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TarefaRepository tarefaRepository;

    private Long tarefaExistenteId;

    @BeforeEach
    void setUp() {
        tarefaRepository.deleteAll();
        Tarefa tarefa = new Tarefa();
        tarefa.setTitulo("Estudar Spring Security");
        tarefa.setDescricao("Implementar autenticacao e autorizacao com HTTP Basic");
        tarefa.setPrazo(LocalDate.of(2026, 12, 10));
        tarefa.setStatus("PENDENTE");
        tarefaExistenteId = tarefaRepository.save(tarefa).getId();
    }

    @Test
    void requisicaoSemCredenciaisDeveRetornar401() throws Exception {
        mockMvc.perform(get("/tarefas"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/tarefas/{id}", tarefaExistenteId))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/tarefas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Nova tarefa\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/tarefas/{id}", tarefaExistenteId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requisicaoComSenhaIncorretaDeveRetornar401() throws Exception {
        mockMvc.perform(get("/tarefas")
                        .with(httpBasic("user", "senha_errada")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioUserPodeListarBuscarECadastrarTarefas() throws Exception {
        mockMvc.perform(get("/tarefas")
                        .with(httpBasic("user", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Estudar Spring Security"));

        mockMvc.perform(get("/tarefas/{id}", tarefaExistenteId)
                        .with(httpBasic("user", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(tarefaExistenteId));

        mockMvc.perform(post("/tarefas")
                        .with(httpBasic("user", "123456"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Fazer testes\",\"descricao\":\"Testar no Thunder Client\",\"prazo\":\"2026-12-15\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Fazer testes"))
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void usuarioUserNaoPodeExcluirTarefaEDeveReceber403() throws Exception {
        mockMvc.perform(delete("/tarefas/{id}", tarefaExistenteId)
                        .with(httpBasic("user", "123456")))
                .andExpect(status().isForbidden());
    }

    @Test
    void usuarioAdminPodeListarBuscarCadastrarEExcluirTarefa() throws Exception {
        mockMvc.perform(get("/tarefas")
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/tarefas/{id}", tarefaExistenteId)
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tarefas")
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Tarefa do admin\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/tarefas/{id}", tarefaExistenteId)
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isNoContent());
    }
}
