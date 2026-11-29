package bank.account;

import bank.core.Customer;
import bank.exception.AccountFrozenException;
import bank.exception.BankException;
import bank.exception.InvalidAmountException;
import bank.rule.InterestPolicy;
import bank.rule.WithdrawalRule;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base account. Differences between account kinds (overdraft, withdrawal limits, interest)
 * are injected as strategies, so new account kinds need no change here (open/closed).
 */
public abstract class Account {
    private final String id;
    private final Customer owner;
    private final AccountType type;
    private final List<WithdrawalRule> withdrawalRules;
    private final InterestPolicy interestPolicy;
    private final List<Transaction> transactions = new ArrayList<>();
    private BigDecimal balance = BigDecimal.ZERO.setScale(2);
    private boolean frozen;

    protected Account(String id, Customer owner, AccountType type,
                      List<WithdrawalRule> withdrawalRules, InterestPolicy interestPolicy) {
        this.id = id;
        this.owner = owner;
        this.type = type;
        this.withdrawalRules = List.copyOf(withdrawalRules);
        this.interestPolicy = interestPolicy;
    }

    public String getId() { return id; }
    public Customer getOwner() { return owner; }
    public AccountType getType() { return type; }
    public BigDecimal getBalance() { return balance; }
    public boolean isFrozen() { return frozen; }

    public List<Transaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactions);
    }

    public void freeze() { frozen = true; }
    public void unfreeze() { frozen = false; }

    public void deposit(BigDecimal amount, LocalDate date) throws BankException {
        credit(amount, date, TransactionType.DEPOSIT);
    }

    public void withdraw(BigDecimal amount, LocalDate date) throws BankException {
        debit(amount, date, TransactionType.WITHDRAWAL);
    }

    /** Money arriving from another account of the same bank. */
    public void receiveTransfer(BigDecimal amount, LocalDate date) throws BankException {
        credit(amount, date, TransactionType.TRANSFER_IN);
    }

    /** Money leaving towards another account of the same bank; same rules as a withdrawal. */
    public void sendTransfer(BigDecimal amount, LocalDate date) throws BankException {
        debit(amount, date, TransactionType.TRANSFER_OUT);
    }

    /** Credits one month of interest; returns the interest paid (may be zero). */
    public BigDecimal applyMonthlyInterest(LocalDate date) throws BankException {
        assertActive();
        BigDecimal interest = interestPolicy.monthlyInterest(balance);
        if (interest.signum() > 0) {
            balance = balance.add(interest);
            record(TransactionType.INTEREST, interest, date);
        }
        return interest;
    }

    public void assertActive() throws AccountFrozenException {
        if (frozen) {
            throw new AccountFrozenException("Account " + id + " is frozen");
        }
    }

    private void credit(BigDecimal amount, LocalDate date, TransactionType kind)
            throws BankException {
        assertActive();
        requirePositive(amount);
        balance = balance.add(amount);
        record(kind, amount, date);
    }

    private void debit(BigDecimal amount, LocalDate date, TransactionType kind)
            throws BankException {
        assertActive();
        requirePositive(amount);
        for (WithdrawalRule rule : withdrawalRules) {
            rule.verify(this, amount, date);
        }
        balance = balance.subtract(amount);
        record(kind, amount, date);
    }

    private void requirePositive(BigDecimal amount) throws InvalidAmountException {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidAmountException("Amount must be positive but was " + amount);
        }
    }

    private void record(TransactionType kind, BigDecimal amount, LocalDate date) {
        transactions.add(new Transaction(id + "-" + (transactions.size() + 1),
                kind, amount, date, balance));
    }
}
