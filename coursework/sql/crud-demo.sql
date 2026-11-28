-- Demonstration only: all changes are rolled back.
START TRANSACTION;
INSERT INTO sparks(player,amount) VALUES ('crud_example',100);
INSERT INTO sparks_history(player,amount,operation,reason,date)
VALUES ('crud_example',100,'GIVE','CRUD demo',1793059200000);
UPDATE sparks SET amount=amount-40 WHERE player='crud_example' AND amount>=40;
INSERT INTO sparks_history(player,amount,operation,reason,date)
VALUES ('crud_example',40,'TAKE','CRUD demo',1793059200001);
SELECT b.player,b.amount,h.operation,h.amount,h.reason
FROM sparks b JOIN sparks_history h ON h.player=b.player WHERE b.player='crud_example';
-- Delete child rows first: the balance FK has ON DELETE RESTRICT.
DELETE FROM sparks_history WHERE player='crud_example';
DELETE FROM sparks WHERE player='crud_example';
ROLLBACK;
