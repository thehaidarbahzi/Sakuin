ALTER TABLE transactions
    ADD CONSTRAINT transactions_type_valid CHECK (type IN ('expense', 'income'));

CREATE TABLE user_balances (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    balance NUMERIC(20, 2) NOT NULL DEFAULT 0,
    CONSTRAINT user_balances_balance_nonnegative CHECK (balance >= 0)
);

INSERT INTO user_balances (user_id, balance)
SELECT u.id,
       GREATEST(0::NUMERIC, COALESCE(SUM(CASE t.type
           WHEN 'income' THEN t.amount
           WHEN 'expense' THEN -t.amount
           ELSE 0
       END), 0))::NUMERIC(20, 2)
FROM users u
LEFT JOIN transactions t ON t.user_id = u.id
GROUP BY u.id;

CREATE FUNCTION maintain_user_balance() RETURNS TRIGGER AS $$
DECLARE
    old_delta NUMERIC(20, 2);
    new_delta NUMERIC(20, 2);
BEGIN
    IF TG_OP IN ('UPDATE', 'DELETE') THEN
        old_delta := CASE OLD.type
            WHEN 'income' THEN OLD.amount
            WHEN 'expense' THEN -OLD.amount
        END;
        UPDATE user_balances
        SET balance = balance - old_delta
        WHERE user_id = OLD.user_id;
    END IF;

    IF TG_OP IN ('INSERT', 'UPDATE') THEN
        new_delta := CASE NEW.type
            WHEN 'income' THEN NEW.amount
            WHEN 'expense' THEN -NEW.amount
        END;
        INSERT INTO user_balances (user_id, balance)
        VALUES (NEW.user_id, 0)
        ON CONFLICT (user_id) DO NOTHING;
        UPDATE user_balances
        SET balance = balance + new_delta
        WHERE user_id = NEW.user_id;
    END IF;

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER transactions_maintain_user_balance
AFTER INSERT OR UPDATE OR DELETE ON transactions
FOR EACH ROW EXECUTE FUNCTION maintain_user_balance();
