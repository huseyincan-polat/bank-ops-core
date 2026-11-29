package bank.core;

import bank.account.Account;
import bank.account.AccountFactory;
import bank.account.AccountType;
import bank.account.Transaction;
import bank.exception.AccountNotFoundException;
import bank.exception.BankException;
import bank.exception.CustomerNotFoundException;
import bank.exception.InvalidAmountException;
import bank.exception.InvalidTransferException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Facade: the single entry point for all account operations. */
public class Bank {
    private final AccountFactory accountFactory;
    private final IdGenerator idGenerator;
    private final Map<String, Customer> customers = new LinkedHashMap<>();
    private final Map<String, Account> accounts = new LinkedHashMap<>();

    public Bank(AccountFactory accountFactory, IdGenerator idGenerator) {
        this.accountFactory = accountFactory;
        this.idGenerator = idGenerator;
    }

    public Customer registerCustomer(String name) {
        Customer customer = new Customer(idGenerator.next("CUS"), name);
        customers.put(customer.getId(), customer);
        return customer;
    }

    public Customer getCustomer(String customerId) throws CustomerNotFoundException {
        Customer customer = customers.get(customerId);
        if (customer == null) {
            throw new CustomerNotFoundException("Unknown customer: " + customerId);
        }
        return customer;
    }

    public Account getAccount(String accountId) throws AccountNotFoundException {
        Account account = accounts.get(accountId);
        if (account == null) {
            throw new AccountNotFoundException("Unknown account: " + accountId);
        }
        return account;
    }

    public Account openAccount(String customerId, AccountType type,
                               BigDecimal initialDeposit, LocalDate date) throws BankException {
        Customer owner = getCustomer(customerId);
        if (initialDeposit == null || initialDeposit.signum() < 0) {
            throw new InvalidAmountException("Initial deposit must not be negative");
        }
        Account account = accountFactory.create(type, idGenerator.next("ACC"), owner);
        if (initialDeposit.signum() > 0) {
            account.deposit(initialDeposit, date);
        }
        accounts.put(account.getId(), account);
        return account;
    }

    public void deposit(String accountId, BigDecimal amount, LocalDate date) throws BankException {
        getAccount(accountId).deposit(amount, date);
    }

    public void withdraw(String accountId, BigDecimal amount, LocalDate date) throws BankException {
        getAccount(accountId).withdraw(amount, date);
    }

    public void transfer(String fromId, String toId, BigDecimal amount, LocalDate date)
            throws BankException {
        if (fromId.equals(toId)) {
            throw new InvalidTransferException("Cannot transfer to the same account");
        }
        Account from = getAccount(fromId);
        Account to = getAccount(toId);
        // Check the target first so a failing credit can never leave a half-done transfer.
        to.assertActive();
        from.sendTransfer(amount, date);
        to.receiveTransfer(amount, date);
    }

    public List<Transaction> getTransactionHistory(String accountId)
            throws AccountNotFoundException {
        return getAccount(accountId).getTransactionHistory();
    }

    public void freezeAccount(String accountId) throws AccountNotFoundException {
        getAccount(accountId).freeze();
    }

    public void unfreezeAccount(String accountId) throws AccountNotFoundException {
        getAccount(accountId).unfreeze();
    }

    /** Credits monthly interest to every non-frozen account; returns how many were credited. */
    public int applyMonthlyInterest(LocalDate date) throws BankException {
        int credited = 0;
        for (Account account : accounts.values()) {
            if (account.isFrozen()) {
                continue;
            }
            if (account.applyMonthlyInterest(date).signum() > 0) {
                credited++;
            }
        }
        return credited;
    }
}
