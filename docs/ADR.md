# Registros de Decisões Arquiteturais (ADRs) - Debate Técnico

Neste documento, expomos de forma transparente e assertiva os principais *trade-offs* e escolhas de design da CleanPay API. Como desenvolvedores experientes, sabemos que toda decisão de arquitetura acarreta um custo. Aqui defendo as opções adotadas demonstrando que o ganho compensa - e muito - a conta paga.

## O Contexto da Escolha

A adoção da Arquitetura Hexagonal (Clean Architecture) neste projeto nasceu de uma provocação acadêmica. Após a resolução de problemas complexos de agendamentos e conflitos de horários em sistemas anteriores, o objetivo era elevar o patamar de exigência técnica. A escolha de uma Wallet API — com seus desafios inerentes de concorrência massiva e integridade financeira estrita — serviu como o "laboratório de estresse" perfeito para implementar e testar a teoria das Arquiteturas Limpas na prática.

O que se segue, portanto, não é uma defesa cega de purismo arquitetural, mas sim o relato pragmático de como essas escolhas teóricas se justificaram (ou sofreram necessárias adaptações) frente aos desafios reais do domínio financeiro.

---

## ADR 01: Modelagem de Domínio e Encapsulamento

### Problema
Sistemas "CRUD-like" tendem a gerar Modelos Anêmicos. Nessas arquiteturas, as entidades servem apenas como "sacos de dados" cheios de *Getters* e *Setters* genéricos (`@Data` do Lombok), enquanto regras vitais vazam para dezenas de `Services`. A consequência? O saldo de uma conta poderia ser subscrito com `account.setBalance()` corrompendo toda a consistência da carteira.

### Solução Adotada
Implementamos um **Rich Domain Model**. A entidade `Account` é a única dona do seu estado e responsável por orquestrar como o dinheiro entra e sai. Adotamos o Lombok no Domínio com enorme restrição: somente `@Getter` e `@Builder`.

### Justificativa e Trade-offs
A escolha pelo Rich Domain garante que seja impossível burlar regras financeiras. O estado interno só se altera via comportamentos de negócio restritos, como `debit()` e `credit()`.

**O Trade-off:** Exigimos mais esforço mental do desenvolvedor que precisará ler e compreender o modelo de domínio (que tem regras de `isActive()`, saldo suficiente, valores positivos, etc.), abandonando a conveniência imediatista dos sets.

O uso do Lombok foi mantido para reduzir boilerplates mecânicos de construtores, mas sem comprometer a integridade:

```java
// domain/model/Account.java
@Getter
@Builder
public class Account {
    // ... campos encapsulados

    public void debit(BigDecimal amount) {
        if (!isActive()) throw new BusinessException("A conta está bloqueada.");
        if (this.balance.compareTo(amount) < 0) throw new BusinessException("Saldo Insuficente");
        this.balance = this.balance.subtract(amount);
    }
}
```
**Resposta aos puristas:** "Lombok não afeta o purismo do Domínio?" – Desde que usado estritamente para `Getters` estruturais e *Builders* em POJOs, o Lombok economiza linhas e gera bytecodes inofensivos em tempo de compilação sem acoplar nossa classe a bibliotecas de *runtime*. Protege-se a semântica sem sacrificar a sanidade de quem lê.

---

## ADR 02: Estratégia de Persistência e Histórico

### Problema
Como lidar com *rollbacks* reais (estornos financeiros) sem ferir o princípio da contabilidade básica de Imutabilidade? O dinheiro movimentado não deveria sumir do mapa ao darmos um simples "DELETE" na transação do banco de dados, caso o usuário solicite um estorno de depósito errado.

### Solução Adotada
Implementação de estornos puramente **Append-Only**. O método `reverse(UUID transactionId)` cria uma novíssima transação do tipo `REVERSAL` referenciando a transação original (`reversedTransactionId`).

### Justificativa e Trade-offs
Manipular (com `UPDATE` ou `DELETE`) os registros ou saldos do passado destrói completamente o princípio de *Ledger* exigido em ambientes bancários e corrompe a auditoria ("Double Spending/Ghost Money").

Ao fazermos um extrato (Statement), o histórico do usuário evidencia tanto o Depósito precipitado quanto a posterior Reversão daquele valor.

```java
// application/service/TransactionService.java
private Transaction registerReversal(Account account, BigDecimal amount, String description, UUID reversedTransactionId) {
    return this.transactionRepository.save(
            Transaction.builder() // Inserimos NOVO registro
                    .accountId(account.getId())
                    .balanceAfter(account.getBalance())
                    .amount(amount)
                    .type(TransactionType.REVERSAL)
                    .reversedTransactionId(reversedTransactionId)
                    .build()
    );
}
```

**O Trade-off:** Consumimos muito mais espaço em disco e o banco incha mais rápido, já que o volume de registros duplica caso o usuário faça repetidos estornos. Contudo, em finanças, armazenamento é muito mais barato do que auditoria manual para descobrir "para onde o dinheiro foi" após um DELETE físico silencioso na base de dados.

---

## ADR 03: Gestão de Dependências e Ports

### Problema
À medida que a aplicação escala, a comunicação entre domínios ou entre Casos de Uso costumam acabar em espaguetes ("Service A" depende de "Service B", que depende do "Service A" e do Hibernate). Precisávamos blindar o core.

### Solução Adotada
Aplicação rigorosa da "Inversão de Dependência". O Uso do padrão de **Ports & Adapters**, com interfaces (`Ports`) desenhando fronteiras estritas entre as lógicas em vez de instanciar classes concretas espalhadas.

### Justificativa e Trade-offs
Quando declaramos `TransferUseCases`, forçamos qualquer um que queira lidar com Transferência a consumir uma interface, não um Serviço diretamente.

As regras internas evitam *dependências circulares* através do compartilhamento seletivo ou pela delegação segura da orquestração via *Ports*. Em vez de chamar o JPA, chamamos o `AccountRepository` de domínio (a "Port"). Quem faz a ponte com o banco de dados e os adaptadores Web é exclusivamente a borda externa da nossa aplicação.

**O Trade-off:** Temos uma proliferação de classes/interfaces de Mapeadores e Ports que inicialmente parecem redundantes ao mapear o domínio a cada interação. No entanto, este isolamento salvaguarda o projeto inteiro contra trocas de infraestrutura. Um dia o RabbitMQ e o Oracle surgirão, e a aplicação Core simplesmente não será tocada.

---

## ADR 04: Pragmatismo vs. Purismo (O @Transactional)

### Problema
Para seguirmos a Clean Architecture como um livro-texto dogmático, deveríamos ter criado e implementado O nosso próprio gerenciador lógico transacional (*Unit of Work*) para lidar com *Commits* ou *Rollbacks* na camada de Orquestração de Negócios (os *Application Services*/Use Cases).

### Solução Adotada
Anotamos explicitamente os métodos da camada *Application Service* com o dogmaticamente temido **`@Transactional`** do pacote Spring (`org.springframework.transaction.annotation.Transactional` ou `jakarta.transaction.Transactional`).

### Justificativa e Trade-offs
Essa foi a nossa **concessão pragmática principal**. Sim, abrimos mão de 100% de isenção de infraestrutura na camada de serviço (Application), mas os motivos justificam-se imensamente em um nível de projeto do mundo real.

**A Defesa Técnica:**
A integração de um `@Transactional` provê um invólucro gigantesco de engenharia AOP (Aspect-Oriented Programming) que resolve conexões falhas, commit blocks e rollbacks automáticos. Substituir o Spring `TransactionManager` por um padrão criado "do zero" na unha seria injetar **complexidade acidental** e retrabalho de meses para, essencialmente, reinventar a roda ao lidar com concorrência otimista e pessimista.

```java
// application/service/TransferService.java
@Transactional // <- O toque do pragmatismo
@Override
public Transfer create(TransferCommand command) {
    // 1. Busca Accounts
    // 2. Debita Source / Credita Target (Lógica Total no DOMÍNIO)
    // 3. Salva Alterações no Banco
    // Se estourarmos aqui um BusinessException por limite falho, TODO o fluxo dá Rollback automático sem comprometer meio centavo.
}
```

O core (Camada De Domínio – `Account.java`, `Transaction.java`) continua absolutamente agnóstico e sem `@Transactional`. Nós comprometemos o orquestrador (Camada *Application*), garantindo a velocidade de entrega exigida pelos negócios e delegando segurança transacional para um pacote extensamente estabilizado na indústria Java. Entendemos os prós e os contras de cada "desvio", e o custo-benefício desta ferramenta é, de longe, vantajoso.

---

## ADR 05: Auto-Suficiência da Infraestrutura de Dados

### Problema
Projetos Java frequentemente sofrem da "Síndrome do Script Perdido" durante o *setup* do ambiente, onde cada novo desenvolvedor (ou esteira CI/CD) precisa rodar manualmente dezenas de `.sql` obsoletos. Em uma arquitetura financeira, os estados do banco devem evoluir em estrita sintonia com as versões da aplicação, eliminando as ambiguidades de infraestrutura.

### Solução Adotada
Tornamos o deploy de dados **"Self-Contained"** via Flyway:
1. **Verificação/Criação Automática**: O projeto garante a existência do banco de dados (via `DatabaseCreationListener`/conexão administrativa) antes mesmo da inicialização do Spring Data.
2. **Versionamento Estrito**: O Flyway governa as evoluções do *schema*.

### Justificativa e Trade-offs
Assumimos e controlamos a gerência de Banco de Dados de dentro do código (*Infrastructure as Code - Data*). Em um projeto crítico, é intolerável que o time perca tempo descobrindo que um campo do novo modelo da API exige uma coluna que não existe no *schema* em Produção.

Ao iniciarmos a API, o banco simplesmente *nasce pronto*. Sem dependências externas além do serviço relacional base.

**O Trade-off:** Incrementa-se consideravelmente a complexidade do *startup* do projeto, embutindo lógicas JDBC manuais apenas para criar o Database (caso ele não exista) antes do framework tomar controle principal, bem como exige rigor absoluto da equipe com arquivos de migração imutáveis (`V1__...`, `V2__...`). Mas, em contrapartida, asseguramos o "Zero-setup": quem baixar o repositório clica no Play e tudo passa a existir harmonicamente.

---

## ADR 06: Documentação de Rotas Viva (Swagger + Scalar)

### Problema
À medida que APIs financeiras evoluem, manter documentações estáticas ou *Postman Collections* isoladas em pastas de repositórios fatalmente leva à desatualização em relação ao código real. Uma API sem contratos (schemas de entrada/saída) explícitos obriga engenheiros clientes a descobrir as "regras" por meio de *trial-and-error*, ferindo a produtividade.

### Solução Adotada
Implementação de **Documentação Viva e Interativa** diretamente acoplada aos *Controllers* da camada *Infrastructure*. Utilizamos o spec OpenAPI 3 (Swagger) gerado automaticamente e optamos por expor as rotas utilizando a interface amigável do **Scalar** (que exibe clientes REST para diversas linguagens nativamente ao lado da modelagem).

### Justificativa e Trade-offs
O código torna-se a única fonte da verdade (*Single Source of Truth*). Sempre que um `TransferCommand` ganhar um novo campo, o *schema* do Scalar refletirá isso em tempo real assim que o servidor subir. O foco aqui foi pura e simples Developer Experience (DX) para quem irá consumir este projeto acadêmico – ou produtos profissionais similares.

**O Trade-off:** Sujar levemente as classes visíveis da *borda externa* (nossos Web Adapters / *Controllers*) com anotações verbosas (`@Operation`, `@ApiResponses`, `@Schema`). A camada Web fica mais densa de ler, mas como estipulado no ADR 03, essa "sujeira" jamais invade nossos Casos de Uso ou Entidades de Domínio, pagando alegremente o preço na camada correta em prol do benefício claro de quem vai integrar com as rotas.
