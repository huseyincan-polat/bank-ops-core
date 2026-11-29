package bank.rule;

import bank.account.Account;
import bank.exception.InsufficientFundsException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Balance may not drop below minus the overdraft limit (limit 0 = no overdraft). */
public class OverdraftRule implements WithdrawalRule {
    private final BigDecimal overdraftLimit;

    public OverdraftRule(BigDecimal overdraftLimit) {
        if (overdraftLimit == null || overdraftLimit.signum() < 0) {
            throw new IllegalArgumentException("overdraft limit must be >= 0");
        }
        this.overdraftLimit = overdraftLimit;
    }

    @Override
    public void verify(Account account, BigDecimal amount, LocalDate date)
            throws InsufficientFundsException {
        BigDecimal after = account.getBalance().subtract(amount);
        if (after.compareTo(overdraftLimit.negate()) < 0) {
            throw new InsufficientFundsException("Insufficient funds: balance "
                    + account.getBalance() + ", requested " + amount
                    + ", overdraft limit " + overdraftLimit);
        }
    }
}
