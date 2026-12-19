-- fixed ids so settlement accounts are the same in every environment
INSERT INTO accounts (id, currency, balance, type)
VALUES ('00000000-0000-7000-8000-000000000001', 'GHS', 0, 'SETTLEMENT'),
       ('00000000-0000-7000-8000-000000000002', 'USD', 0, 'SETTLEMENT'),
       ('00000000-0000-7000-8000-000000000003', 'EUR', 0, 'SETTLEMENT');
