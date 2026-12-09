-- =====================================================================
-- RESQNOW - Database script (MySQL 8)
-- Run this whole file once in MySQL Workbench.
-- Re-running it RESETS all tables and demo data.
-- Demo logins:  admin@resqnow.com / admin123
--               suresh@resqnow.com (and other responders) / responder123
-- =====================================================================
CREATE DATABASE IF NOT EXISTS resqnow CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE resqnow;

-- Drop children first, parents last (foreign keys)
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS emergency_history;
DROP TABLE IF EXISTS assignments;
DROP TABLE IF EXISTS emergencies;
DROP TABLE IF EXISTS responders;
DROP TABLE IF EXISTS admins;

-- 1. ADMINS (dispatchers) ------------------------------------------------
CREATE TABLE admins (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,          -- PBKDF2 hash, never plain text
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. RESPONDERS ----------------------------------------------------------
CREATE TABLE responders (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    phone         VARCHAR(15)  NOT NULL,
    responder_type ENUM('Ambulance','Fire','Police','Disaster','General') NOT NULL,
    vehicle_no    VARCHAR(30),
    availability  ENUM('Available','Busy','Offline') NOT NULL DEFAULT 'Offline',
    is_active     TINYINT(1) NOT NULL DEFAULT 1,   -- 0 = removed (kept for history)
    password_hash VARCHAR(200) NOT NULL,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_resp_avail (availability, responder_type)
) ENGINE=InnoDB;

-- 3. EMERGENCIES (anonymous - NO citizen account, phone and GPS optional) --
CREATE TABLE emergencies (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    reference_no     VARCHAR(25) NOT NULL UNIQUE,   -- e.g. RQN-20261201-0001
    category         ENUM('Medical','Fire','Road Accident','Police','Disaster','Other') NOT NULL,
    description      VARCHAR(500),                  -- optional
    phone            VARCHAR(15),                   -- optional
    latitude         DECIMAL(10,7),                 -- NULL if GPS failed
    longitude        DECIMAL(10,7),
    location_address VARCHAR(255),
    location_source  ENUM('GPS','MANUAL','UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
    priority         ENUM('Low','Medium','High','Critical') NOT NULL DEFAULT 'Medium',
    status           ENUM('Pending','Assigned','Accepted','On the Way','Arrived','Resolved','Cancelled')
                     NOT NULL DEFAULT 'Pending',
    created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at      DATETIME,
    INDEX idx_em_status (status),
    INDEX idx_em_category (category),
    INDEX idx_em_priority (priority),
    INDEX idx_em_created (created_at),
    CONSTRAINT chk_lat CHECK (latitude  IS NULL OR latitude  BETWEEN -90  AND 90),
    CONSTRAINT chk_lng CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
) ENGINE=InnoDB;

-- 4. ASSIGNMENTS (which responder was sent to which emergency) -------------
CREATE TABLE assignments (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    emergency_id  INT NOT NULL,
    responder_id  INT NOT NULL,
    assigned_by   INT NOT NULL,                     -- admin who assigned
    assigned_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at   DATETIME,
    arrived_at    DATETIME,
    completed_at  DATETIME,
    is_active     TINYINT(1) NOT NULL DEFAULT 1,    -- 0 after resolved / reassigned
    CONSTRAINT fk_as_em   FOREIGN KEY (emergency_id) REFERENCES emergencies(id),
    CONSTRAINT fk_as_resp FOREIGN KEY (responder_id) REFERENCES responders(id),
    CONSTRAINT fk_as_adm  FOREIGN KEY (assigned_by)  REFERENCES admins(id),
    INDEX idx_as_resp (responder_id, is_active),
    INDEX idx_as_em (emergency_id, is_active)
) ENGINE=InnoDB;

-- 5. EMERGENCY_HISTORY (every status change = one row) --------------------
CREATE TABLE emergency_history (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    emergency_id    INT NOT NULL,
    status          VARCHAR(20) NOT NULL,
    note            VARCHAR(255),
    changed_by_role ENUM('CITIZEN','ADMIN','RESPONDER','SYSTEM') NOT NULL,
    changed_by_id   INT,                            -- NULL for citizen/system
    changed_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_hist_em FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    INDEX idx_hist_em (emergency_id, changed_at)
) ENGINE=InnoDB;

-- 6. NOTIFICATIONS --------------------------------------------------------
CREATE TABLE notifications (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    recipient_role ENUM('ADMIN','RESPONDER') NOT NULL,
    recipient_id   INT,                             -- NULL = all admins
    emergency_id   INT NOT NULL,
    message        VARCHAR(255) NOT NULL,
    is_read        TINYINT(1) NOT NULL DEFAULT 0,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_nt_em FOREIGN KEY (emergency_id) REFERENCES emergencies(id) ON DELETE CASCADE,
    INDEX idx_nt_recipient (recipient_role, recipient_id, is_read)
) ENGINE=InnoDB;

-- =====================================================================
-- SAMPLE DATA (for demonstration)
-- =====================================================================
INSERT INTO admins (id, full_name, email, password_hash) VALUES
(1, 'Dispatch Admin', 'admin@resqnow.com', '65536:6d1adf4e133b72e39212e1bdd9743560:183bd4e6bee1a7f8addaef4b54dd2dd925016ae5edaae9b3b7acec75e8cc79e2');

INSERT INTO responders (id, full_name, email, phone, responder_type, vehicle_no, availability, password_hash) VALUES
(1, 'Suresh Kumar', 'suresh@resqnow.com', '9845000001', 'Ambulance', 'KA-01-AB-1001', 'Busy',      '65536:95cc99114704f5b8047803ee29834984:fb989e09dee1c7b489cc65c228242aa9b0ada10ba8de86533add835528156035'),
(2, 'Divya Rao',    'divya@resqnow.com',  '9845000002', 'Ambulance', 'KA-01-AB-1002', 'Available', '65536:95cc99114704f5b8047803ee29834984:fb989e09dee1c7b489cc65c228242aa9b0ada10ba8de86533add835528156035'),
(3, 'Kiran Gowda',  'kiran@resqnow.com',  '9845000003', 'Fire',      'KA-05-FE-2001', 'Available', '65536:95cc99114704f5b8047803ee29834984:fb989e09dee1c7b489cc65c228242aa9b0ada10ba8de86533add835528156035'),
(4, 'Farah Khan',   'farah@resqnow.com',  '9845000004', 'Police',    'KA-03-PC-3001', 'Available', '65536:95cc99114704f5b8047803ee29834984:fb989e09dee1c7b489cc65c228242aa9b0ada10ba8de86533add835528156035'),
(5, 'Arjun Nair',   'arjun@resqnow.com',  '9845000005', 'Disaster',  'KA-02-DR-4001', 'Offline',   '65536:95cc99114704f5b8047803ee29834984:fb989e09dee1c7b489cc65c228242aa9b0ada10ba8de86533add835528156035');

INSERT INTO emergencies
(id, reference_no, category, description, phone, latitude, longitude, location_address, location_source, priority, status, created_at, resolved_at) VALUES
(1,'RQN-20261201-0001','Medical','Person collapsed near the metro entrance, not responding.','9800000001',12.9757000,77.6068000,'MG Road Metro Station, Bengaluru','GPS','High','Pending', NOW() - INTERVAL 5 MINUTE, NULL),
(2,'RQN-20261201-0002','Fire','Smoke coming from a second-floor flat.',NULL,12.9784000,77.6408000,'Indiranagar 2nd Stage, Bengaluru','GPS','Critical','Pending', NOW() - INTERVAL 3 MINUTE, NULL),
(3,'RQN-20261201-0003','Road Accident','Two-wheeler skid, rider conscious but injured.','9800000003',12.9177000,77.6233000,'Silk Board Junction, Bengaluru','GPS','High','On the Way', NOW() - INTERVAL 25 MINUTE, NULL),
(4,'RQN-20261201-0004','Police','Suspicious group near parked vehicles.',NULL,12.9352000,77.6245000,'Koramangala 5th Block, Bengaluru','MANUAL','Medium','Resolved', NOW() - INTERVAL 190 MINUTE, NOW() - INTERVAL 130 MINUTE),
(5,'RQN-20261201-0005','Medical','Elderly person with chest pain.','9800000005',12.9698000,77.7500000,'Whitefield Main Road, Bengaluru','GPS','Critical','Resolved', NOW() - INTERVAL 310 MINUTE, NOW() - INTERVAL 240 MINUTE),
(6,'RQN-20261201-0006','Fire','Small kitchen fire, residents safe.','9800000006',12.9250000,77.5938000,'Jayanagar 4th Block, Bengaluru','GPS','Medium','Resolved', NOW() - INTERVAL 1560 MINUTE, NOW() - INTERVAL 1500 MINUTE),
(7,'RQN-20261201-0007','Other','Fallen tree blocking the lane.',NULL,13.0358000,77.5970000,'Hebbal Flyover Service Road','MANUAL','Low','Pending', NOW() - INTERVAL 40 MINUTE, NULL),
(8,'RQN-20261201-0008','Disaster','Water logging, residents need help.',NULL,NULL,NULL,'Location not available','UNKNOWN','Medium','Pending', NOW() - INTERVAL 12 MINUTE, NULL);

INSERT INTO assignments (emergency_id, responder_id, assigned_by, assigned_at, accepted_at, arrived_at, completed_at, is_active) VALUES
(3,1,1, NOW() - INTERVAL 20 MINUTE,  NOW() - INTERVAL 18 MINUTE,  NULL, NULL, 1),
(4,4,1, NOW() - INTERVAL 180 MINUTE, NOW() - INTERVAL 175 MINUTE, NOW() - INTERVAL 160 MINUTE, NOW() - INTERVAL 130 MINUTE, 0),
(5,2,1, NOW() - INTERVAL 300 MINUTE, NOW() - INTERVAL 296 MINUTE, NOW() - INTERVAL 280 MINUTE, NOW() - INTERVAL 240 MINUTE, 0),
(6,3,1, NOW() - INTERVAL 1550 MINUTE,NOW() - INTERVAL 1545 MINUTE,NOW() - INTERVAL 1530 MINUTE,NOW() - INTERVAL 1500 MINUTE,0);

INSERT INTO emergency_history (emergency_id, status, note, changed_by_role, changed_by_id, changed_at) VALUES
(1,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 5 MINUTE),
(2,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 3 MINUTE),
(3,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 25 MINUTE),
(3,'Assigned','Assigned to Suresh Kumar','ADMIN',1, NOW() - INTERVAL 20 MINUTE),
(3,'Accepted','Responder accepted','RESPONDER',1, NOW() - INTERVAL 18 MINUTE),
(3,'On the Way','Responder is on the way','RESPONDER',1, NOW() - INTERVAL 17 MINUTE),
(4,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 190 MINUTE),
(4,'Assigned','Assigned to Farah Khan','ADMIN',1, NOW() - INTERVAL 180 MINUTE),
(4,'Accepted','Responder accepted','RESPONDER',4, NOW() - INTERVAL 175 MINUTE),
(4,'On the Way','Responder is on the way','RESPONDER',4, NOW() - INTERVAL 172 MINUTE),
(4,'Arrived','Responder reached the location','RESPONDER',4, NOW() - INTERVAL 160 MINUTE),
(4,'Resolved','Situation handled','RESPONDER',4, NOW() - INTERVAL 130 MINUTE),
(5,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 310 MINUTE),
(5,'Assigned','Assigned to Divya Rao','ADMIN',1, NOW() - INTERVAL 300 MINUTE),
(5,'Accepted','Responder accepted','RESPONDER',2, NOW() - INTERVAL 296 MINUTE),
(5,'Arrived','Responder reached the location','RESPONDER',2, NOW() - INTERVAL 280 MINUTE),
(5,'Resolved','Patient shifted to hospital','RESPONDER',2, NOW() - INTERVAL 240 MINUTE),
(6,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 1560 MINUTE),
(6,'Assigned','Assigned to Kiran Gowda','ADMIN',1, NOW() - INTERVAL 1550 MINUTE),
(6,'Arrived','Responder reached the location','RESPONDER',3, NOW() - INTERVAL 1530 MINUTE),
(6,'Resolved','Fire extinguished','RESPONDER',3, NOW() - INTERVAL 1500 MINUTE),
(7,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 40 MINUTE),
(8,'Pending','Request submitted by citizen','CITIZEN',NULL, NOW() - INTERVAL 12 MINUTE);

INSERT INTO notifications (recipient_role, recipient_id, emergency_id, message, is_read, created_at) VALUES
('ADMIN',NULL,1,'New Medical emergency RQN-20261201-0001',0, NOW() - INTERVAL 5 MINUTE),
('ADMIN',NULL,2,'New Fire emergency RQN-20261201-0002',0, NOW() - INTERVAL 3 MINUTE),
('ADMIN',NULL,8,'New Disaster emergency RQN-20261201-0008 (no location)',0, NOW() - INTERVAL 12 MINUTE),
('RESPONDER',1,3,'New assignment: RQN-20261201-0003 at Silk Board Junction',1, NOW() - INTERVAL 20 MINUTE);
