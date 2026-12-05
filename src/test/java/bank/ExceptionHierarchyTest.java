package bank;

import static org.junit.jupiter.api.Assertions.*;

import bank.exception.*;
import org.junit.jupiter.api.Test;

class ExceptionHierarchyTest {
    @Test
    void bankException_canBeThrownAndKeepsItsMessage() {
        BankException e = assertThrows(BankException.class, () -> {
            throw new BankException("base failure");
        });
        assertEquals("base failure", e.getMessage());
    }

    @Test
    void specificExceptions_areCaughtAsBankException() {
        assertThrows(BankException.class, () -> {
            throw new InsufficientFundsException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new AccountFrozenException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new InvalidAmountException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new AccountNotFoundException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new CustomerNotFoundException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new WithdrawalLimitExceededException("x");
        });
        assertThrows(BankException.class, () -> {
            throw new InvalidTransferException("x");
        });
    }

    @Test
    void bankException_isCheckedException() {
        assertFalse(RuntimeException.class.isAssignableFrom(BankException.class));
    }
}
