# ToDoList API — Autenticação e Autorização com Spring Security

Adaptação do projeto-base [roberta-ifpr/todolist](https://github.com/roberta-ifpr/todolist) para incluir **autenticação** (HTTP Basic com usuários em memória e senhas codificadas) e **autorização** baseada em perfis (`USER` e `ADMIN`) utilizando Spring Security.

---

## Como executar e testar a aplicação

### Pré-requisitos
- Java 21
- MySQL (ou MariaDB) rodando localmente com o banco `todolist` criado e credenciais configuradas em `src/main/resources/application.properties` (padrão do projeto: usuário `aluno` e senha `aluno`, porta `3306`).

Exemplo para criar o banco no MySQL:
```sql
CREATE DATABASE IF NOT EXISTS todolist;
```

### Executando a aplicação
Na raiz do projeto:

```bash
./mvnw spring-boot:run
```

> **Linux/macOS:** caso o `java` padrão do sistema não seja o 21, defina `JAVA_HOME`:
> ```bash
> JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw spring-boot:run
> ```

A API ficará disponível em `http://localhost:8080`.

### Executando os testes automatizados
O projeto inclui testes de integração (`SecurityIntegrationTests`) que validam todos os cenários de autenticação e autorização usando banco H2 em memória (sem precisar do MySQL rodando):

```bash
./mvnw test
```

### Testando no Thunder Client ou Postman
1. Selecione o método HTTP e informe o endereço (ex.: `http://localhost:8080/tarefas`).
2. Na aba **Auth**, selecione **Basic Auth** (ou **None** para testar sem credenciais).
3. Informe o usuário e a senha conforme a tabela abaixo.
4. Para `POST /tarefas`, na aba **Body** (tipo `JSON`), envie por exemplo:
   ```json
   {
     "titulo": "Estudar Spring Security",
     "descricao": "Implementar autenticação e autorização com HTTP Basic",
     "prazo": "2026-12-15"
   }
   ```

---

## Credenciais de demonstração

Os usuários estão configurados em memória na classe `br.edu.ifpr.todolist.config.SecurityConfig`, com senhas codificadas utilizando `BCryptPasswordEncoder`:

| Usuário | Senha | Perfil (Role) | Permissões |
| :--- | :--- | :--- | :--- |
| `user` | `123456` | `USER` | Listar, buscar por ID e cadastrar tarefas |
| `admin` | `admin123` | `ADMIN` | Listar, buscar por ID, cadastrar e excluir tarefas |

---

## Evidências dos testes

### Matriz de testes realizados

| Cenário | Método HTTP | Endereço | Perfil / Credenciais | Código de resposta | Resultado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Requisição sem credenciais | `GET` | `http://localhost:8080/tarefas` | Sem autenticação | `401 Unauthorized` | Acesso bloqueado |
| Requisição com senha incorreta | `GET` | `http://localhost:8080/tarefas` | `user` / `senha_errada` | `401 Unauthorized` | Credenciais rejeitadas |
| Cadastro de tarefa pelo `USER` | `POST` | `http://localhost:8080/tarefas` | `USER` (`user` / `123456`) | `200 OK` | Tarefa criada com status `PENDENTE` |
| Listagem de tarefas pelo `USER` | `GET` | `http://localhost:8080/tarefas` | `USER` (`user` / `123456`) | `200 OK` | Lista JSON retornada |
| Busca por ID pelo `USER` | `GET` | `http://localhost:8080/tarefas/1` | `USER` (`user` / `123456`) | `200 OK` | Tarefa retornada |
| Tentativa de exclusão pelo `USER` | `DELETE` | `http://localhost:8080/tarefas/1` | `USER` (`user` / `123456`) | `403 Forbidden` | Autenticado, porém sem permissão |
| Exclusão realizada pelo `ADMIN` | `DELETE` | `http://localhost:8080/tarefas/1` | `ADMIN` (`admin` / `admin123`) | `204 No Content` | Tarefa removida com sucesso |

### Exemplos de requisições (`curl` / equivalentes no Thunder Client e Postman)

1. **Sem credenciais (`401 Unauthorized`):**
   ```bash
   curl -i http://localhost:8080/tarefas
   # HTTP/1.1 401 Unauthorized
   ```

2. **Senha incorreta (`401 Unauthorized`):**
   ```bash
   curl -i -u user:senha_errada http://localhost:8080/tarefas
   # HTTP/1.1 401 Unauthorized
   ```

3. **Cadastro e listagem com perfil `USER` (`200 OK`):**
   ```bash
   curl -i -u user:123456 -X POST http://localhost:8080/tarefas \
     -H "Content-Type: application/json" \
     -d '{"titulo":"Estudar Spring Security","descricao":"Atividade prática","prazo":"2026-12-15"}'
   # HTTP/1.1 200 OK
   # {"id":1,"titulo":"Estudar Spring Security","descricao":"Atividade prática","prazo":"2026-12-15","status":"PENDENTE"}

   curl -i -u user:123456 http://localhost:8080/tarefas
   # HTTP/1.1 200 OK
   ```

4. **Tentativa de exclusão de tarefa existente com perfil `USER` (`403 Forbidden`):**
   ```bash
   curl -i -u user:123456 -X DELETE http://localhost:8080/tarefas/1
   # HTTP/1.1 403 Forbidden
   ```

5. **Exclusão de tarefa existente com perfil `ADMIN` (`204 No Content`):**
   ```bash
   curl -i -u admin:admin123 -X DELETE http://localhost:8080/tarefas/1
   # HTTP/1.1 204 No Content
   ```

> Os mesmos cenários também estão automatizados em `src/test/java/br/edu/ifpr/todolist/SecurityIntegrationTests.java` e validados via `./mvnw test` (6 testes executados, 0 falhas).

---

## Respostas às questões

### 1. Qual é a diferença entre autenticação e autorização? Exemplifique com o projeto.
- **Autenticação** é o processo de verificar **quem é** o usuário que está fazendo a requisição, validando suas credenciais (como usuário e senha).
- **Autorização** é o processo de verificar **o que esse usuário autenticado tem permissão para fazer**, com base em seus perfis (roles) ou autoridades.

**Exemplo no projeto:** quando enviamos `DELETE /tarefas/1` com `user:123456`, o Spring Security primeiro **autentica** o usuário (confirma que `user` existe e que a senha bate com o hash armazenado). Em seguida, na etapa de **autorização**, verifica que a operação `DELETE /tarefas/**` exige o perfil `ADMIN`; como o usuário possui apenas o perfil `USER`, o acesso é negado com `403 Forbidden`. Já para `GET /tarefas` ou `POST /tarefas`, o mesmo usuário `user` é autenticado e autorizado (`200 OK`).

### 2. Para que servem `SecurityFilterChain`, `UserDetailsService` e `PasswordEncoder`?
- **`SecurityFilterChain`**: define a cadeia de filtros de segurança HTTP aplicada às requisições que chegam à API. É onde configuramos as regras de autorização por rota e método HTTP, o mecanismo de autenticação (`httpBasic`), a política de sessão (`STATELESS`) e o tratamento de CSRF.
- **`UserDetailsService`**: interface responsável por carregar os dados do usuário (username, senha codificada e roles/autoridades) durante o processo de autenticação. No projeto, foi implementada com `InMemoryUserDetailsManager`, mantendo os usuários `user` e `admin` em memória.
- **`PasswordEncoder`**: interface responsável por codificar (gerar hash) das senhas e comparar a senha enviada na requisição com o hash armazenado de forma segura, evitando senhas em texto puro. No projeto, utilizamos `BCryptPasswordEncoder`.

### 3. Qual é a diferença entre os códigos HTTP `401` e `403`?
- **`401 Unauthorized`** (não autenticado): indica que a requisição não possui credenciais válidas de autenticação — seja porque nenhuma credencial foi enviada, ou porque o usuário/senha estão incorretos.
- **`403 Forbidden`** (proibido / sem autorização): indica que o servidor identificou o usuário (ou bloqueou a requisição por outra regra de segurança, como CSRF), mas o usuário **não tem permissão** para executar aquela operação específica.

No projeto: acessar `GET /tarefas` sem credenciais ou com senha errada retorna `401`; tentar executar `DELETE /tarefas/1` autenticado como `user` retorna `403`.

### 4. Como as regras de acesso foram configuradas?
As regras foram definidas no método `securityFilterChain` da classe `SecurityConfig` utilizando `authorizeHttpRequests`:

```java
.authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.GET, "/tarefas", "/tarefas/**").hasAnyRole("USER", "ADMIN")
        .requestMatchers(HttpMethod.POST, "/tarefas").hasAnyRole("USER", "ADMIN")
        .requestMatchers(HttpMethod.DELETE, "/tarefas/**").hasRole("ADMIN")
        .anyRequest().authenticated()
)
```

- `GET /tarefas` e `GET /tarefas/**` (listar e buscar por ID): permitidos para `USER` e `ADMIN`.
- `POST /tarefas` (cadastrar tarefa): permitido para `USER` e `ADMIN`.
- `DELETE /tarefas/**` (excluir tarefa): permitido apenas para `ADMIN`.
- `.anyRequest().authenticated()`: exige autenticação para qualquer outro endpoint, garantindo que nenhuma rota fique aberta por padrão.
- Além disso, `.sessionManagement(...STATELESS)` garante que a API não crie sessão HTTP (`JSESSIONID`), exigindo credenciais válidas a cada requisição.

### 5. O que é CSRF e como foi tratado no projeto?
**CSRF (Cross-Site Request Forgery)** é um tipo de ataque em que um site malicioso induz o navegador de um usuário já autenticado a enviar requisições indesejadas (como `POST`, `PUT` ou `DELETE`) para outra aplicação, aproveitando-se de cookies de sessão enviados automaticamente pelo navegador.

Por padrão, o Spring Security ativa a proteção CSRF e exige um token CSRF em requisições que alteram estado (`POST`, `PUT`, `DELETE`). Se essa proteção permanecer ativa em uma API REST testada via Thunder Client, Postman ou `curl`, requisições `POST /tarefas` ou `DELETE /tarefas/1` retornam **`403 Forbidden`** mesmo quando o usuário está autenticado e tem o perfil correto — justamente porque o erro `403` pode indicar bloqueio de CSRF e não necessariamente falta de permissão do perfil.

Como esta aplicação é uma **API REST stateless** autenticada via cabeçalho `Authorization` (**HTTP Basic**) — e não via cookies de sessão de navegador —, a proteção CSRF foi desabilitada explicitamente na `SecurityFilterChain`:

```java
.csrf(csrf -> csrf.disable())
.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```
