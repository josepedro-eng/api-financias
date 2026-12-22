# API de Controle Financeiro

API REST para controle de finanças pessoais: cada usuário cria sua conta, registra receitas e despesas por categoria e consulta o resumo do mês.

## Funcionalidades

**Interface web (front-end)**
- Tela de login e cadastro
- Painel do mês com receitas, despesas e saldo, gráfico de despesas por categoria e navegação entre meses
- Lista de lançamentos com filtro por tipo, e criação, edição e exclusão
- Gerenciamento de categorias
- Layout responsivo (computador e celular)

**API**

- Cadastro e login com senha criptografada (BCrypt) e token JWT
- Categorias de receita e de despesa, com categorias padrão criadas no cadastro
- Lançamentos com descrição, valor, data e categoria (o tipo vem da categoria)
- Filtro de lançamentos por mês, tipo e categoria
- Resumo do mês: total de receitas, total de despesas, saldo e gastos por categoria com percentual
- Cada usuário só acessa os próprios dados
- Validação dos dados com mensagens claras de erro
- Documentação interativa com Swagger
- Testes de integração com JUnit e MockMvc

## Tecnologias

Java 21 · Spring Boot 4 · HTML, CSS e JavaScript (front-end) · Spring Security (OAuth2 Resource Server / JWT) · Spring Data JPA · PostgreSQL · Docker Compose · springdoc-openapi (Swagger) · JUnit 5 · H2 (testes)

## Como rodar

Pré-requisitos: Java 21 e Docker Desktop aberto.

```
./mvnw spring-boot:run
```

No Windows (PowerShell):

```
.\mvnw.cmd spring-boot:run
```

O Spring Boot sobe o PostgreSQL sozinho pelo `compose.yaml`. Depois é só abrir:

- Aplicação: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

No Swagger, crie uma conta em `POST /api/auth/cadastro`, copie o `token` da resposta, clique em **Authorize** e cole o token.

## Rodar os testes

```
.\mvnw.cmd test
```

Os testes usam um banco H2 em memória, então não precisam do Docker.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| POST | /api/auth/cadastro | Cria a conta e devolve o token |
| POST | /api/auth/login | Entra e devolve o token |
| GET | /api/categorias | Lista as categorias |
| POST | /api/categorias | Cria uma categoria |
| PUT | /api/categorias/{id} | Altera uma categoria |
| DELETE | /api/categorias/{id} | Exclui uma categoria sem lançamentos |
| GET | /api/transacoes?ano=&mes=&tipo=&categoriaId= | Lista os lançamentos do mês |
| POST | /api/transacoes | Cria um lançamento |
| PUT | /api/transacoes/{id} | Altera um lançamento |
| DELETE | /api/transacoes/{id} | Exclui um lançamento |
| GET | /api/resumo?ano=&mes= | Resumo do mês |

## Configuração

| Variável | Uso |
|---|---|
| JWT_SECRET | Chave usada para assinar os tokens. Em produção, use uma chave longa e secreta. |

Desenvolvido por José Pedro Ribeiro Silva.
