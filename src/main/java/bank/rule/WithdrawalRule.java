package bank.rule;

import bank.account.Account;
import bank.exception.BankException;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Strategy: a rule that must hold before money may leave an account. */
public interface WithdrawalRule {
    void verify(Account account, BigDecimal amount, LocalDate date) throws BankException;
}
