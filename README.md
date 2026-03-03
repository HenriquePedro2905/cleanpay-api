# CleanPay API 

 Uma carteira digital desenhada com pragmatismo, blindada por regras de negócio robustas e arquitetura limpa.

## Visão Geral

Sistemas financeiros não são meros CRUDs disfarçados. O verdadeiro desafio não está em persistir dados em tabelas, mas sim em assegurar a **consistência inegociável** de saldos, evitar condições de corrida (Double Spending), garantir idempotência e rastreabilidade total (Ledger).

A **CleanPay API** foi arquitetada para solucionar exatamente este problema. É uma API de carteira digital robusta para depósitos, saques e transferências P2P (Peer-to-Peer), construída sob o princípio de que **nenhum centavo é criado ou destruído sem auditoria**.

### 📖 Registro de Decisões Arquiteturais (ADRs)
Para detalhes profundos das decisões difíceis e *trade-offs* que moldaram este projeto em seu cerne (incluindo o uso do Lombok, versionamento do banco e a quebra do purismo arquitetural com `@Transactional`), **[confira o nosso documento de ADRs clicando aqui](docs/ADR.md)**.

## Arquitetura: Do Laboratório Acadêmico à Defesa do Domínio

A adoção da **Arquitetura Hexagonal (Clean Architecture)** nasceu, primeiramente, de uma provocação acadêmica e pessoal. Após lidar extensivamente com sistemas complexos baseados em agendamentos e resolução de conflitos de horários, o objetivo era **elevar a barra técnica**. A escolha de construir uma **Wallet API** forneceu o cenário de criticidade ideal — lidando com concorrência paralela e integridade estrita prevenida por *locks* de banco — para testar a teoria da Arquitetura Limpa em um ambiente imperdoável.

O que começou como um laboratório prático provou-se rapidamente a abordagem mais segura para modelar o domínio. Em sistemas financeiros, o "Coração da Aplicação" (as regras sobre o dinheiro) nunca deve conhecer o mundo externo (seja o PostgreSQL ou a interface Web). 

Ao isolar nossa lógica de negócio em uma camada de **Domínio** independente do Spring, nós garantimos:
1. **Longevidade:** Podemos mudar o framework amanhã, mas as regras financeiras permanecem intactas.
2. **Segurança:** Bloqueamos manipulações indevidas do fluxo financeiro por camadas superficiais da aplicação.
3. **Testabilidade Absoluta:** As regras são testadas na velocidade da luz (testes unitários puros Java), sem a lentidão de subir contextos do Spring ou gerenciar containers do banco de dados a todo instante.


## Destaque Técnico: Rich Domain Model

Longe das entidades "anêmicas" tradicionais preenchidas de *Getters* e *Setters* públicos onde qualquer um altera o saldo (*setBalance(9999)*), adotamos um **Rich Domain Model**.

Nossa entidade `Account` é a única autoridade que decide o que acontece com o saldo. O estado é manipulado exclusivamente por comportamentos de negócio expressivos, como `credit()` e `debit()`.

Veja a barreira protetora que criamos:

```java
public void debit(BigDecimal amount) {
    if (!isActive()){
        throw new BusinessException("A conta está bloqueada ou inativa.");
    }
    if (this.balance.compareTo(amount) < 0) {
        throw new BusinessException("Saldo Insuficente para realizar a operação");
    }
    // O salto é deduzido de forma segura
    this.balance = this.balance.subtract(amount);
}
```

O saldo (`balance`) não tem *Setter*. Para que alguém modifique um saldo na API, essa pessoa é forçada a passar pelos portões de validação da própria entidade.

## Tecnologias Utilizadas

Nossa stack não reinventa a roda; ela usa ferramentas provadas em batalha para focar no que importa:
- **Java 17+:** Orientação a objetos madura e performance estabelecida no setor bancário.
- **Spring Boot 3:** Para alta produtividade nas camadas de roteamento (Web Adapter) e integração sem nos amarrarmos ao núcleo.
- **PostgreSQL:** Suporte impecável a transações ACID, garantindo que nossas cláusulas *FOR UPDATE* (Pessimistic Locking) evitem condições de corrida.
- **Lombok:** Produtividade ao remover código *boilerplate*, mas aplicado com **extremo cuidado** (Zero `@Data` no Domínio).

## Documentação da API e Rotas

Uma API financeira não é útil se os desenvolvedores que a consomem não souberem como integrá-la. Para garantir uma experiência de Integração de excelência (Developer Experience - DX) e fornecer contratos de dados imutáveis, o projeto possui documentação viva interativa construída diretamente nos *endpoints*.

O mapeamento das rotas, *schemas* de requisição/resposta, e autenticação (quando aplicável) estão expostos de forma interativa via **Swagger/OpenAPI** e **Scalar** (uma interface moderna, responsiva e amigável para explorar e testar as requisições, que foi adotada como documentação oficial no projeto).

Após iniciar a API, você pode acessar e testar todas as rotas diretamente do navegador:
- [Documentação Interativa (Scalar) - Recomendado](http://localhost:8080/scalar)
- [Swagger UI Tradicional](http://localhost:8080/swagger-ui/index.html)
- [Especifição OpenAPI (JSON)](http://localhost:8080/v3/api-docs)

## Auto-suficiência e Execução

A API foi configurada para ser auto-suficiente: não há necessidade de rodar scripts manuais para preparar o banco de dados. O sistema gerencia sua própria infraestrutura de dados durante a inicialização:
- **Criação Automática**: A aplicação se encarrega de criar o banco de dados caso não exista.
- **Migrações Controladas (Flyway)**: A evolução do *schema* de dados é gerenciada e rastreada via Flyway, eliminando inconsistências entre ambientes.

Colocar este projeto em pé exige apenas ter o Docker e o Java disponíveis. O banco subirá via `docker-compose`.

```bash
# 1. Clone o repositório
git clone https://github.com/pedro/cleanpay.git
cd cleanpay/api

# 2. Configure as Variáveis de Ambiente
# Crie seu arquivo .env copiando o modelo de exemplo configurado.
cp .env.example .env

# 3. Suba o ambiente de infraestrutura (PostgreSQL)
docker-compose up -d

# 4. Compile e rode os testes da aplicação
./mvnw clean install

# 5. Inicie a API
./mvnw spring-boot:run
```

A API estará disponível por padrão em `http://localhost:8080`.
