package bank.rule;

import bank.account.Account;
import bank.account.TransactionType;
import bank.exception.WithdrawalLimitExceededException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

/** At most maxPerMonth outgoing operations (withdrawals and outgoing transfers) per month. */
public class MonthlyWithdrawalLimitRule implements WithdrawalRule {
    private final int maxPerMonth;

    public MonthlyWithdrawalLimitRule(int maxPerMonth) {
        if (maxPerMonth < 1) {
            throw new IllegalArgumentException("limit must be >= 1");
        }
        this.maxPerMonth = maxPerMonth;
    }

    @Override
    public void verify(Account account, BigDecimal amount, LocalDate date)
            throws WithdrawalLimitExceededException {
        YearMonth month = YearMonth.from(date);
        long used = account.getTransactionHistory().stream()
                .filter(t -> t.getType() == TransactionType.WITHDRAWAL
                        || t.getType() == TransactionType.TRANSFER_OUT)
                .filter(t -> YearMonth.from(t.getDate()).equals(month))
                .count();
        if (used >= maxPerMonth) {
            throw new WithdrawalLimitExceededException("Monthly withdrawal limit of "
                    + maxPerMonth + " reached for " + month);
        }
    }
}
