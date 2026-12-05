# bank-ops-core

Banking domain for the Advanced OOP final project (Project 2): a small bank with checking and savings accounts.
There is no main method and no user interface; the code runs only through the JUnit tests.

## Features

- Register customers and open checking or savings accounts
- Deposit, withdraw and transfer between accounts
- Transaction history per account
- Monthly interest and freezing / unfreezing of accounts

| | Checking | Savings |
|---|---|---|
| Overdraft | up to 500 | none |
| Withdrawals per month | unlimited | at most 3 |
| Monthly interest | 0.1% | 0.5% |

## Design

- **Strategy**: `WithdrawalRule` and `InterestPolicy` give each account type its own rules.
- **Factory**: `AccountFactory` creates accounts so `Bank` does not know the concrete classes.
- **Facade**: `Bank` is the single entry point for all operations.
- **Checked exceptions**: `BankException` is the base class; specific subclasses describe each failure.
- Dates are always passed as parameters (no system clock), and ids come from an injected `IdGenerator`.

The class diagram is in [docs/uml.png](docs/uml.png).

## Project layout

```
src/main/java/bank/
  account/    Account, CheckingAccount, SavingsAccount, Transaction, factories
  core/       Bank, Customer, id generators
  rule/       withdrawal rules and interest policies
  exception/  BankException and its subclasses
src/test/java/bank/   JUnit 5 tests
```

## Run the tests

Requires Java 21 and Maven.

```bash
mvn test
```
