ALTER TABLE leave_balances
    DROP CONSTRAINT ck_leave_balance_values,
    ADD CONSTRAINT ck_leave_balance_values CHECK (allocated_days >= 0 AND used_days >= 0);
