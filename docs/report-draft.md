# Advanced OOP Final Project Report: Banking

Hüseyin Can Polat · Project 2 (Banking) · GitHub: https://github.com/huseyincan-polat/bank-ops-core

> TASLAK: Kendi cümlelerinle yeniden yaz. Sözlü savunmada bu bölümlerin hepsini anlatabilmen gerekiyor.

## 1. Design overview

The system manages the account operations of a small bank. There is no main method; everything is exercised by JUnit tests.

![UML class diagram](uml.png)

The same diagram as editable text (Mermaid):

```mermaid
classDiagram
    class Bank {
        +registerCustomer(name) Customer
        +openAccount(customerId, type, initialDeposit, date) Account
        +deposit(accountId, amount, date)
        +withdraw(accountId, amount, date)
        +transfer(fromId, toId, amount, date)
        +getTransactionHistory(accountId) List~Transaction~
        +freezeAccount(accountId)
        +unfreezeAccount(accountId)
        +applyMonthlyInterest(date) int
    }
    class Account {
        <<abstract>>
        -balance
        -frozen
        +deposit(amount, date)
        +withdraw(amount, date)
        +sendTransfer(amount, date)
        +receiveTransfer(amount, date)
        +applyMonthlyInterest(date) BigDecimal
        +freeze()
        +unfreeze()
    }
    class CheckingAccount
    class SavingsAccount
    class Transaction
    class Customer
    class AccountFactory {
        <<interface>>
        +create(type, id, owner) Account
    }
    class StandardAccountFactory
    class IdGenerator {
        <<interface>>
        +next(prefix) String
    }
    class WithdrawalRule {
        <<interface>>
        +verify(account, amount, date)
    }
    class OverdraftRule
    class MonthlyWithdrawalLimitRule
    class InterestPolicy {
        <<interface>>
        +monthlyInterest(balance) BigDecimal
    }
    class PercentageInterestPolicy
    Bank --> AccountFactory
    Bank --> IdGenerator
    Bank o-- Account
    Bank o-- Customer
    Account <|-- CheckingAccount
    Account <|-- SavingsAccount
    Account o-- Transaction
    Account --> WithdrawalRule
    Account --> InterestPolicy
    AccountFactory <|.. StandardAccountFactory
    WithdrawalRule <|.. OverdraftRule
    WithdrawalRule <|.. MonthlyWithdrawalLimitRule
    InterestPolicy <|.. PercentageInterestPolicy
```

Classes:
- **Bank**: entry point (facade). Keeps customers and accounts, validates requests and delegates to accounts.
- **Account / CheckingAccount / SavingsAccount**: hold the balance, history and frozen state. The two subclasses only differ in the rules and interest policy they pass to the base class.
- **Transaction**: immutable record (type, amount, date, balance after).
- **WithdrawalRule, OverdraftRule, MonthlyWithdrawalLimitRule**: checks that run before money leaves an account.
- **InterestPolicy, PercentageInterestPolicy**: how much interest one month earns.
- **AccountFactory, StandardAccountFactory, IdGenerator, SequentialIdGenerator**: creation and id generation, injected into Bank.

Rules: Checking has a 500 overdraft, unlimited withdrawals, 0.1% monthly interest. Savings has no overdraft, at most 3 withdrawals per month, 0.5% monthly interest.

## 2. Patterns

| Pattern | Problem it solves | Why it fits |
|---|---|---|
| Strategy (WithdrawalRule, InterestPolicy) | Checking and savings need different withdrawal and interest rules. | Rules are separate objects; a new account kind combines existing rules without `if/else` on the type. |
| Factory (AccountFactory) | Bank should not know concrete account classes. | `Bank` asks the factory; tests can inject another factory. |
| Facade (Bank) | Callers should not coordinate accounts, ids and validation themselves. | One class offers all use cases from the assignment. |
| Dependency injection (IdGenerator, AccountFactory) | Random or hidden dependencies make tests unpredictable. | Ids are deterministic in tests. |

## 3. Exceptions

`BankException` (checked, extends `Exception`) is the base. Subclasses: `InvalidAmountException`, `InsufficientFundsException`, `AccountFrozenException`, `AccountNotFoundException`, `CustomerNotFoundException`, `WithdrawalLimitExceededException`, `InvalidTransferException`.

They are checked because these are expected business failures the caller must handle (insufficient funds is not a programming bug). Invalid constructor arguments of rules use the standard `IllegalArgumentException`, since they are programmer errors. No method returns null or prints errors.

## 4. SOLID

- **S (single responsibility)**: `Transaction` only records, `OverdraftRule` only checks the balance, `Bank` only coordinates.
- **O (open/closed)**: a new account kind or rule is a new class using existing interfaces; `Account` does not change.
- **L (Liskov)**: `CheckingAccount` and `SavingsAccount` can be used wherever `Account` is expected; both behave the same way for deposit, history and freezing.
- **I (interface segregation)**: `WithdrawalRule`, `InterestPolicy`, `AccountFactory` and `IdGenerator` each have a single method.
- **D (dependency inversion)**: `Bank` depends on `AccountFactory` and `IdGenerator`, not concrete classes; `Account` depends on `WithdrawalRule` and `InterestPolicy`.

## 5. Testing

56 JUnit 5 tests in `AccountTest`, `BankTest` and `RuleTest`. Each public method is tested for success and failure, and every exception class is thrown by at least one test. Test names say the behavior (e.g. `withdraw_checking_beyondOverdraft_throwsInsufficientFunds`).

- **Not tested**: trivial getters and setters, as the assignment allows.
- **Redesigned for testability**: all dates are parameters (no system clock); ids come from an injected `IdGenerator`; transfer checks the target account first so a failing transfer leaves nothing half-done.
- **Known limitation**: all state is in memory; no concurrency handling.
