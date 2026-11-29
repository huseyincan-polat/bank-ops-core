package bank.account;

import bank.core.Customer;

public class StandardAccountFactory implements AccountFactory {
    @Override
    public Account create(AccountType type, String id, Customer owner) {
        return switch (type) {
            case CHECKING -> new CheckingAccount(id, owner);
            case SAVINGS -> new SavingsAccount(id, owner);
        };
    }
}
