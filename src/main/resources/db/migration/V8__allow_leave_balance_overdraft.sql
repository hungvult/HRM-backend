-- Cho phép duyệt đơn nghỉ vượt số dư phép: bỏ ràng buộc used_days <= allocated_days.
-- Đánh số V8 vì môi trường test đã áp dụng V6/V7 (chưa có trong repo).
ALTER TABLE leave_balances
    DROP CONSTRAINT IF EXISTS ck_leave_balance_values,
    ADD CONSTRAINT ck_leave_balance_values CHECK (allocated_days >= 0 AND used_days >= 0);
