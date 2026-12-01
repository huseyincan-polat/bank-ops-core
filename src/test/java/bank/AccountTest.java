package bank;

import static org.junit.jupiter.api.Assertions.*;

import bank.account.*;
import bank.core.Customer;
import bank.exception.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountTest {
    static final LocalDate JAN_5 = LocalDate.of(2026, 1, 5);
    static final LocalDate FEB_5 = LocalDate.of(2026, 2, 5);

    Customer owner = new Customer("CUS-1", "Ali");
    CheckingAccount checking;
    SavingsAccount savings;

    static BigDecimal bd(String v) { return new BigDecimal(v); }

    static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, bd(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @BeforeEach
    void setUp() {
        checking = new CheckingAccount("ACC-1", owner);
        savings = new SavingsAccount("ACC-2", owner);
    }

    // ---- deposit ----
    @Test
    void deposit_increasesBalanceAndRecordsTransaction() throws BankException {
        checking.deposit(bd("100"), JAN_5);
        assertMoney("100", checking.getBalance());
        Transaction t = checking.getTransactionHistory().get(0);
        assertEquals(TransactionType.DEPOSIT, t.getType());
        assertEquals(JAN_5, t.getDate());
        assertMoney("100", t.getBalanceAfter());
    }

    @Test
    void deposit_zeroAmount_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class, () -> checking.deposit(BigDecimal.ZERO, JAN_5));
    }

    @Test
    void deposit_negativeAmount_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class, () -> checking.deposit(bd("-1"), JAN_5));
    }

    @Test
    void deposit_nullAmount_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class, () -> checking.deposit(null, JAN_5));
    }

    @Test
    void deposit_onFrozenAccount_throwsAccountFrozen() {
        checking.freeze();
        assertThrows(AccountFrozenException.class, () -> checking.deposit(bd("10"), JAN_5));
    }

    // ---- withdraw: checking ----
    @Test
    void withdraw_checking_reducesBalance() throws BankException {
        checking.deposit(bd("100"), JAN_5);
        checking.withdraw(bd("40"), JAN_5);
        assertMoney("60", checking.getBalance());
        assertEquals(TransactionType.WITHDRAWAL, checking.getTransactionHistory().get(1).getType());
    }

    @Test
    void withdraw_checking_canUseOverdraftUpToLimit() throws BankException {
        checking.withdraw(bd("500"), JAN_5);
        assertMoney("-500", checking.getBalance());
    }

    @Test
    void withdraw_checking_beyondOverdraft_throwsInsufficientFunds() {
        assertThrows(InsufficientFundsException.class, () -> checking.withdraw(bd("500.01"), JAN_5));
    }

    @Test
    void withdraw_failure_leavesBalanceAndHistoryUnchanged() throws BankException {
        checking.deposit(bd("10"), JAN_5);
        assertThrows(InsufficientFundsException.class, () -> checking.withdraw(bd("1000"), JAN_5));
        assertMoney("10", checking.getBalance());
        assertEquals(1, checking.getTransactionHistory().size());
    }

    @Test
    void withdraw_invalidAmount_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class, () -> checking.withdraw(bd("0"), JAN_5));
    }

    @Test
    void withdraw_onFrozenAccount_throwsAccountFrozen() {
        checking.freeze();
        assertThrows(AccountFrozenException.class, () -> checking.withdraw(bd("1"), JAN_5));
    }

    // ---- withdraw: savings ----
    @Test
    void withdraw_savings_noOverdraft_throwsInsufficientFunds() throws BankException {
        savings.deposit(bd("100"), JAN_5);
        assertThrows(InsufficientFundsException.class, () -> savings.withdraw(bd("100.01"), JAN_5));
    }

    @Test
    void withdraw_savings_fourthWithdrawalInSameMonth_throwsLimitExceeded() throws BankException {
        savings.deposit(bd("1000"), JAN_5);
        savings.withdraw(bd("10"), JAN_5);
        savings.withdraw(bd("10"), JAN_5);
        savings.withdraw(bd("10"), JAN_5);
        assertThrows(WithdrawalLimitExceededException.class, () -> savings.withdraw(bd("10"), JAN_5));
    }

    @Test
    void withdraw_savings_limitResetsInNextMonth() throws BankException {
        savings.deposit(bd("1000"), JAN_5);
        for (int i = 0; i < 3; i++) {
            savings.withdraw(bd("10"), JAN_5);
        }
        savings.withdraw(bd("10"), FEB_5);
        assertMoney("960", savings.getBalance());
    }

    // ---- transfers on account level ----
    @Test
    void sendTransfer_recordsTransferOut() throws BankException {
        checking.deposit(bd("100"), JAN_5);
        checking.sendTransfer(bd("30"), JAN_5);
        assertMoney("70", checking.getBalance());
        assertEquals(TransactionType.TRANSFER_OUT, checking.getTransactionHistory().get(1).getType());
    }

    @Test
    void sendTransfer_countsAgainstSavingsMonthlyLimit() throws BankException {
        savings.deposit(bd("1000"), JAN_5);
        savings.sendTransfer(bd("10"), JAN_5);
        savings.sendTransfer(bd("10"), JAN_5);
        savings.withdraw(bd("10"), JAN_5);
        assertThrows(WithdrawalLimitExceededException.class, () -> savings.sendTransfer(bd("10"), JAN_5));
    }

    @Test
    void receiveTransfer_recordsTransferIn() throws BankException {
        checking.receiveTransfer(bd("25"), JAN_5);
        assertMoney("25", checking.getBalance());
        assertEquals(TransactionType.TRANSFER_IN, checking.getTransactionHistory().get(0).getType());
    }

    @Test
    void receiveTransfer_invalidAmount_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class, () -> checking.receiveTransfer(bd("-5"), JAN_5));
    }

    // ---- interest ----
    @Test
    void applyMonthlyInterest_checking_paysPointOnePercent() throws BankException {
        checking.deposit(bd("1000"), JAN_5);
        BigDecimal interest = checking.applyMonthlyInterest(FEB_5);
        assertMoney("1", interest);
        assertMoney("1001", checking.getBalance());
        assertEquals(TransactionType.INTEREST, checking.getTransactionHistory().get(1).getType());
    }

    @Test
    void applyMonthlyInterest_savings_paysHalfPercent() throws BankException {
        savings.deposit(bd("1000"), JAN_5);
        assertMoney("5", savings.applyMonthlyInterest(FEB_5));
        assertMoney("1005", savings.getBalance());
    }

    @Test
    void applyMonthlyInterest_zeroBalance_paysNothingAndRecordsNothing() throws BankException {
        assertMoney("0", savings.applyMonthlyInterest(FEB_5));
        assertTrue(savings.getTransactionHistory().isEmpty());
    }

    @Test
    void applyMonthlyInterest_negativeBalance_paysNothing() throws BankException {
        checking.withdraw(bd("100"), JAN_5);
        assertMoney("0", checking.applyMonthlyInterest(FEB_5));
        assertMoney("-100", checking.getBalance());
    }

    @Test
    void applyMonthlyInterest_onFrozenAccount_throwsAccountFrozen() {
        checking.freeze();
        assertThrows(AccountFrozenException.class, () -> checking.applyMonthlyInterest(FEB_5));
    }

    // ---- freeze ----
    @Test
    void freeze_marksAccountFrozen_andUnfreezeRestores() throws BankException {
        checking.freeze();
        assertTrue(checking.isFrozen());
        checking.unfreeze();
        assertFalse(checking.isFrozen());
        checking.deposit(bd("1"), JAN_5);
    }

    @Test
    void assertActive_onFrozenAccount_throwsAccountFrozen() {
        checking.freeze();
        assertThrows(AccountFrozenException.class, checking::assertActive);
    }

    @Test
    void getTransactionHistory_isReadOnly() {
        assertThrows(UnsupportedOperationException.class,
                () -> checking.getTransactionHistory().add(null));
    }
}
