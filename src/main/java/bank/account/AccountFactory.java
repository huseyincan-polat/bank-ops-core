package bank.account;

import bank.core.Customer;

/** Factory abstraction so the Bank does not depend on concrete account classes. */
public interface AccountFactory {
    Account create(AccountType type, String id, Customer owner);
}
