package bank;

import static org.junit.jupiter.api.Assertions.*;

import bank.account.*;
import bank.core.*;
import bank.exception.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BankTest {
    static final LocalDate JAN_5 = LocalDate.of(2026, 1, 5);
    static final LocalDate FEB_5 = LocalDate.of(2026, 2, 5);

    Bank bank;
    Customer ali;

    static BigDecimal bd(String v) { return new BigDecimal(v); }

    static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, bd(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @BeforeEach
    void setUp() {
        bank = new Bank(new StandardAccountFactory(), new SequentialIdGenerator());
        ali = bank.registerCustomer("Ali");
    }

    // ---- customers / lookup ----
    @Test
    void registerCustomer_assignsIdAndCanBeFound() throws BankException {
        assertEquals("Ali", bank.getCustomer(ali.getId()).getName());
    }

    @Test
    void getCustomer_unknownId_throwsCustomerNotFound() {
        assertThrows(CustomerNotFoundException.class, () -> bank.getCustomer("nope"));
    }

    @Test
    void getAccount_unknownId_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.getAccount("nope"));
    }

    // ---- open account ----
    @Test
    void openAccount_checking_createsCheckingWithInitialDeposit() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("200"), JAN_5);
        assertInstanceOf(CheckingAccount.class, a);
        assertMoney("200", a.getBalance());
        assertSame(a, bank.getAccount(a.getId()));
    }

    @Test
    void openAccount_savings_createsSavingsWithZeroBalance() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.SAVINGS, BigDecimal.ZERO, JAN_5);
        assertInstanceOf(SavingsAccount.class, a);
        assertTrue(a.getTransactionHistory().isEmpty());
    }

    @Test
    void openAccount_unknownCustomer_throwsCustomerNotFound() {
        assertThrows(CustomerNotFoundException.class,
                () -> bank.openAccount("nope", AccountType.CHECKING, BigDecimal.ZERO, JAN_5));
    }

    @Test
    void openAccount_negativeInitialDeposit_throwsInvalidAmount() {
        assertThrows(InvalidAmountException.class,
                () -> bank.openAccount(ali.getId(), AccountType.CHECKING, bd("-1"), JAN_5));
    }

    // ---- deposit / withdraw through bank ----
    @Test
    void deposit_viaBank_updatesAccount() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, BigDecimal.ZERO, JAN_5);
        bank.deposit(a.getId(), bd("50"), JAN_5);
        assertMoney("50", a.getBalance());
    }

    @Test
    void deposit_unknownAccount_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.deposit("nope", bd("1"), JAN_5));
    }

    @Test
    void withdraw_viaBank_updatesAccount() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("50"), JAN_5);
        bank.withdraw(a.getId(), bd("20"), JAN_5);
        assertMoney("30", a.getBalance());
    }

    @Test
    void withdraw_unknownAccount_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.withdraw("nope", bd("1"), JAN_5));
    }

    // ---- transfer ----
    @Test
    void transfer_movesMoneyAndRecordsBothSides() throws BankException {
        Account from = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        Account to = bank.openAccount(ali.getId(), AccountType.SAVINGS, BigDecimal.ZERO, JAN_5);
        bank.transfer(from.getId(), to.getId(), bd("40"), JAN_5);
        assertMoney("60", from.getBalance());
        assertMoney("40", to.getBalance());
        assertEquals(TransactionType.TRANSFER_OUT, from.getTransactionHistory().get(1).getType());
        assertEquals(TransactionType.TRANSFER_IN, to.getTransactionHistory().get(0).getType());
    }

    @Test
    void transfer_toSameAccount_throwsInvalidTransfer() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        assertThrows(InvalidTransferException.class,
                () -> bank.transfer(a.getId(), a.getId(), bd("1"), JAN_5));
    }

    @Test
    void transfer_insufficientFunds_throwsAndChangesNothing() throws BankException {
        Account from = bank.openAccount(ali.getId(), AccountType.SAVINGS, bd("10"), JAN_5);
        Account to = bank.openAccount(ali.getId(), AccountType.CHECKING, BigDecimal.ZERO, JAN_5);
        assertThrows(InsufficientFundsException.class,
                () -> bank.transfer(from.getId(), to.getId(), bd("20"), JAN_5));
        assertMoney("10", from.getBalance());
        assertMoney("0", to.getBalance());
    }

    @Test
    void transfer_toFrozenAccount_throwsAndSourceIsUntouched() throws BankException {
        Account from = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        Account to = bank.openAccount(ali.getId(), AccountType.CHECKING, BigDecimal.ZERO, JAN_5);
        bank.freezeAccount(to.getId());
        assertThrows(AccountFrozenException.class,
                () -> bank.transfer(from.getId(), to.getId(), bd("10"), JAN_5));
        assertMoney("100", from.getBalance());
        assertEquals(1, from.getTransactionHistory().size());
    }

    @Test
    void transfer_fromFrozenAccount_throwsAccountFrozen() throws BankException {
        Account from = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        Account to = bank.openAccount(ali.getId(), AccountType.CHECKING, BigDecimal.ZERO, JAN_5);
        bank.freezeAccount(from.getId());
        assertThrows(AccountFrozenException.class,
                () -> bank.transfer(from.getId(), to.getId(), bd("10"), JAN_5));
    }

    @Test
    void transfer_unknownAccount_throwsAccountNotFound() throws BankException {
        Account from = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        assertThrows(AccountNotFoundException.class,
                () -> bank.transfer(from.getId(), "nope", bd("10"), JAN_5));
    }

    // ---- history ----
    @Test
    void getTransactionHistory_returnsTransactionsInOrder() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        bank.withdraw(a.getId(), bd("10"), FEB_5);
        List<Transaction> history = bank.getTransactionHistory(a.getId());
        assertEquals(2, history.size());
        assertEquals(TransactionType.DEPOSIT, history.get(0).getType());
        assertEquals(TransactionType.WITHDRAWAL, history.get(1).getType());
        assertEquals(FEB_5, history.get(1).getDate());
    }

    @Test
    void getTransactionHistory_unknownAccount_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.getTransactionHistory("nope"));
    }

    // ---- freeze ----
    @Test
    void freezeAccount_blocksOperations_andUnfreezeAllowsThemAgain() throws BankException {
        Account a = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("100"), JAN_5);
        bank.freezeAccount(a.getId());
        assertThrows(AccountFrozenException.class, () -> bank.deposit(a.getId(), bd("1"), JAN_5));
        bank.unfreezeAccount(a.getId());
        bank.deposit(a.getId(), bd("1"), JAN_5);
        assertMoney("101", a.getBalance());
    }

    @Test
    void freezeAccount_unknownAccount_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.freezeAccount("nope"));
    }

    @Test
    void unfreezeAccount_unknownAccount_throwsAccountNotFound() {
        assertThrows(AccountNotFoundException.class, () -> bank.unfreezeAccount("nope"));
    }

    // ---- monthly interest ----
    @Test
    void applyMonthlyInterest_creditsEachAccountWithItsOwnRate() throws BankException {
        Account c = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("1000"), JAN_5);
        Account s = bank.openAccount(ali.getId(), AccountType.SAVINGS, bd("1000"), JAN_5);
        int credited = bank.applyMonthlyInterest(FEB_5);
        assertEquals(2, credited);
        assertMoney("1001", c.getBalance());
        assertMoney("1005", s.getBalance());
    }

    @Test
    void applyMonthlyInterest_skipsFrozenAccounts() throws BankException {
        Account c = bank.openAccount(ali.getId(), AccountType.CHECKING, bd("1000"), JAN_5);
        bank.freezeAccount(c.getId());
        assertEquals(0, bank.applyMonthlyInterest(FEB_5));
        assertMoney("1000", c.getBalance());
    }

    // ---- small collaborators ----
    @Test
    void sequentialIdGenerator_producesUniqueIncreasingIds() {
        SequentialIdGenerator gen = new SequentialIdGenerator();
        assertEquals("X-1", gen.next("X"));
        assertEquals("X-2", gen.next("X"));
    }

    @Test
    void standardAccountFactory_createsRequestedType() {
        AccountFactory f = new StandardAccountFactory();
        assertEquals(AccountType.CHECKING, f.create(AccountType.CHECKING, "A", ali).getType());
        assertEquals(AccountType.SAVINGS, f.create(AccountType.SAVINGS, "B", ali).getType());
    }
}
