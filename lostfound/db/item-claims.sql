CREATE TABLE IF NOT EXISTS item_claims (
    id BIGINT NOT NULL AUTO_INCREMENT,
    item_type ENUM('LOST', 'FOUND') NOT NULL,
    item_id INT NOT NULL,
    requester_id INT NOT NULL,
    message VARCHAR(1000) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL,
    requested_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_item_claim_requester (item_type, item_id, requester_id),
    KEY idx_item_claim_requester (requester_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
