PRAGMA foreign_keys = ON;
BEGIN TRANSACTION;
CREATE TABLE IF NOT EXISTS Shift (started_at TEXT NOT NULL,
    start_odometer INTEGER NOT NULL,
    note TEXT NOT NULL,
    ended_at TEXT,
    end_odometer INTEGER,
    status TEXT NOT NULL,
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL);
CREATE TABLE IF NOT EXISTS Ride (shift_id INTEGER NOT NULL,
    amount REAL NOT NULL,
    distance_km REAL NOT NULL,
    ride_at TEXT NOT NULL,
    note TEXT NOT NULL,
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    FOREIGN KEY(shift_id) REFERENCES Shift(id) ON UPDATE NO ACTION ON
    DELETE CASCADE );
CREATE INDEX IF NOT EXISTS index_Ride_shift_id_ride_at ON Ride (shift_id,
    ride_at);
CREATE TABLE IF NOT EXISTS Expense (expense_type_id INTEGER NOT NULL,
    shift_id INTEGER,
    amount REAL NOT NULL,
    spent_at TEXT NOT NULL,
    note TEXT NOT NULL,
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    FOREIGN KEY(shift_id) REFERENCES Shift(id) ON UPDATE NO ACTION ON
    DELETE SET NULL ,
    FOREIGN KEY(expense_type_id) REFERENCES expense_type(id) ON UPDATE NO
    ACTION ON DELETE RESTRICT );
CREATE INDEX IF NOT EXISTS index_Expense_expense_type_id_spent_at ON
    Expense (expense_type_id,
    spent_at);
CREATE INDEX IF NOT EXISTS index_Expense_shift_id ON Expense (shift_id);
CREATE TABLE IF NOT EXISTS expense_type (name TEXT NOT NULL,
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL);
CREATE UNIQUE INDEX IF NOT EXISTS index_expense_type_name ON expense_type
    (name);
CREATE TABLE IF NOT EXISTS Car (brand TEXT NOT NULL,
    model TEXT NOT NULL,
    plate TEXT NOT NULL,
    PRIMARY KEY(plate));
INSERT INTO expense_type(name) VALUES
    ('Топливо'),
    ('Мойка'),
    ('Комиссия агрегатора'),
    ('Связь'),
    ('ТО и ремонт'),
    ('Прочее');
CREATE UNIQUE INDEX one_open ON shift(status) WHERE status='OPEN';
CREATE TRIGGER check_shift_INSERT BEFORE INSERT ON shift WHEN
    NEW.start_odometer<0 OR NEW.status NOT IN ('OPEN','CLOSED') OR
    NEW.end_odometer<NEW.start_odometer OR NEW.ended_at<NEW.started_at OR
    (NEW.status='CLOSED' AND (NEW.end_odometer IS NULL OR NEW.ended_at IS
    NULL)) BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_shift_UPDATE BEFORE UPDATE ON shift WHEN
    NEW.start_odometer<0 OR NEW.status NOT IN ('OPEN','CLOSED') OR
    NEW.end_odometer<NEW.start_odometer OR NEW.ended_at<NEW.started_at OR
    (NEW.status='CLOSED' AND (NEW.end_odometer IS NULL OR NEW.ended_at IS
    NULL)) BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_ride_INSERT BEFORE INSERT ON ride WHEN NEW.amount<=0
    OR NEW.distance_km<=0 BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_ride_UPDATE BEFORE UPDATE ON ride WHEN NEW.amount<=0
    OR NEW.distance_km<=0 BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_expense_INSERT BEFORE INSERT ON expense WHEN
    NEW.amount<=0 BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_expense_UPDATE BEFORE UPDATE ON expense WHEN
    NEW.amount<=0 BEGIN SELECT RAISE(ABORT,'invalid'); END;
CREATE TRIGGER check_expense_type_INSERT BEFORE INSERT ON expense_type
    WHEN length(trim(NEW.name))=0 BEGIN SELECT RAISE(ABORT,'invalid');
    END;
CREATE TRIGGER check_expense_type_UPDATE BEFORE UPDATE ON expense_type
    WHEN length(trim(NEW.name))=0 BEGIN SELECT RAISE(ABORT,'invalid');
    END;
CREATE TRIGGER active_ride BEFORE INSERT ON ride WHEN (SELECT status FROM
    shift WHERE id=NEW.shift_id)='CLOSED' BEGIN SELECT
    RAISE(ABORT,'closed'); END;
COMMIT;