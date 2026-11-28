-- Synthetic data. Run ONLY on a new, isolated demonstration schema.
-- Generated consistently: balances equal GIVE minus TAKE, every sparks-paid
-- opening has a matching Gacha:<case> TAKE. Duplicate keys fail on rerun.

START TRANSACTION;

INSERT INTO sparks(player,amount) VALUES
('soul_krt',2600),
('frostbyte',1400),
('mira_ka',900),
('dendy',700),
('nightowl',3600),
('pixel_fox',1400),
('barsik',900),
('tundra',450),
('voltix',3500),
('kira_m',1600);

INSERT INTO sparks_history(player,amount,operation,reason,date) VALUES
('soul_krt',3600,'GIVE','Store:order#1040',1790858220000),
('frostbyte',1600,'GIVE','admin:event_prize',1790862660000),
('mira_ka',900,'GIVE','Vote:topcraft',1790869320000),
('dendy',800,'GIVE','Daily bonus',1790878200000),
('nightowl',3600,'GIVE','Store:order#1044',1790889300000),
('pixel_fox',1600,'GIVE','admin:event_prize',1790902620000),
('barsik',900,'GIVE','Vote:topcraft',1790918160000),
('tundra',800,'GIVE','Daily bonus',1790935920000),
('soul_krt',900,'TAKE','Gacha:elements',1790953200000),
('voltix',3600,'GIVE','Store:order#1048',1790955900000),
('frostbyte',100,'TAKE','Gacha:elements',1790964660000),
('kira_m',1600,'GIVE','admin:event_prize',1790978100000),
('dendy',100,'TAKE','Gacha:elements',1790989560000),
('pixel_fox',100,'TAKE','Gacha:elements',1791017100000),
('tundra',100,'TAKE','Gacha:elements',1791047280000),
('voltix',100,'TAKE','Gacha:elements',1791063360000),
('soul_krt',100,'TAKE','Gacha:elements',1791097500000),
('frostbyte',100,'TAKE','Gacha:elements',1791134280000),
('pixel_fox',100,'TAKE','Gacha:elements',1791153660000),
('voltix',100,'TAKE','Gacha:elements',1791160860000),
('voltix',100,'GIVE','GachaRollback:elements',1791160867000),
('tundra',250,'TAKE','Shop:night_vision',1791164460000);

INSERT INTO `keys`(nickname,case_name,amount) VALUES
('soul_krt','cosmetics',1),
('frostbyte','cosmetics',1),
('mira_ka','cosmetics',1),
('dendy','cosmetics',5),
('nightowl','cosmetics',4),
('pixel_fox','cosmetics',5),
('barsik','cosmetics',2),
('tundra','cosmetics',1),
('voltix','cosmetics',3),
('kira_m','cosmetics',5);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('soul_krt','elements',10,1790953206500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'diamond_kit',1),
(@demo_session,'iron_kit',2),
(@demo_session,'iron_kit',3),
(@demo_session,'coins_500',4),
(@demo_session,'coins_500',5),
(@demo_session,'fly_1d',6),
(@demo_session,'diamond_kit',7),
(@demo_session,'diamond_kit',8),
(@demo_session,'fly_1d',9),
(@demo_session,'iron_kit',10);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('frostbyte','elements',1,1790964666500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('mira_ka','cosmetics',10,1790976786500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1),
(@demo_session,'halloween_hat',2),
(@demo_session,'coins_500',3),
(@demo_session,'halloween_hat',4),
(@demo_session,'pet_bat',5),
(@demo_session,'halloween_hat',6),
(@demo_session,'halloween_hat',7),
(@demo_session,'coins_500',8),
(@demo_session,'halloween_hat',9),
(@demo_session,'coins_500',10);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('dendy','elements',1,1790989566500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('nightowl','cosmetics',1,1791003006500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('pixel_fox','elements',1,1791017106500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'fly_1d',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('barsik','cosmetics',10,1791031866500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'halloween_hat',1),
(@demo_session,'coins_500',2),
(@demo_session,'halloween_hat',3),
(@demo_session,'halloween_hat',4),
(@demo_session,'halloween_hat',5),
(@demo_session,'halloween_hat',6),
(@demo_session,'pet_bat',7),
(@demo_session,'coins_500',8),
(@demo_session,'coins_500',9),
(@demo_session,'pet_bat',10);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('tundra','elements',1,1791047286500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('voltix','elements',1,1791063366500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'fly_1d',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('kira_m','cosmetics',1,1791080106500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'pet_bat',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('soul_krt','elements',1,1791097506500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('mira_ka','cosmetics',1,1791115566500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('frostbyte','elements',1,1791134286500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'coins_500',1);

INSERT INTO spin_sessions(nickname,case_name,spin_count,date) VALUES('pixel_fox','elements',1,1791153666500);
SET @demo_session=LAST_INSERT_ID();
INSERT INTO spins(session_id,reward,position) VALUES
(@demo_session,'iron_kit',1);

COMMIT;
