CREATE TABLE listing_images (
                                id          BIGINT PRIMARY KEY AUTO_INCREMENT,
                                listing_id  BIGINT NOT NULL,
                                image_url   VARCHAR(500) NOT NULL,
                                sort_order  INT NOT NULL DEFAULT 0,
                                CONSTRAINT fk_image_listing FOREIGN KEY (listing_id)
                                    REFERENCES listings(id) ON DELETE CASCADE
);

CREATE TABLE conversations (
                               id          BIGINT PRIMARY KEY AUTO_INCREMENT,
                               listing_id  BIGINT NOT NULL,
                               buyer_id    BIGINT NOT NULL,
                               seller_id   BIGINT NOT NULL,
                               created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_conv_listing FOREIGN KEY (listing_id) REFERENCES listings(id),
                               CONSTRAINT fk_conv_buyer   FOREIGN KEY (buyer_id)   REFERENCES users(id),
                               CONSTRAINT fk_conv_seller  FOREIGN KEY (seller_id)  REFERENCES users(id),
                               CONSTRAINT uq_conversation UNIQUE (listing_id, buyer_id, seller_id)
);

CREATE TABLE messages (
                          id               BIGINT PRIMARY KEY AUTO_INCREMENT,
                          conversation_id  BIGINT NOT NULL,
                          sender_id        BIGINT NOT NULL,
                          message_text     TEXT NOT NULL,
                          created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          read_at          TIMESTAMP NULL,
                          CONSTRAINT fk_msg_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id),
                          CONSTRAINT fk_msg_sender       FOREIGN KEY (sender_id)       REFERENCES users(id),
                          INDEX idx_message_thread (conversation_id, created_at)
);

CREATE TABLE orders (
                        id             BIGINT PRIMARY KEY AUTO_INCREMENT,
                        listing_id     BIGINT NOT NULL,
                        buyer_id       BIGINT NOT NULL,
                        total_amount   DECIMAL(12,2) NOT NULL,
                        status         VARCHAR(30) NOT NULL,
                        payment_method VARCHAR(30) NOT NULL,
                        created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                            ON UPDATE CURRENT_TIMESTAMP,
                        CONSTRAINT fk_order_listing FOREIGN KEY (listing_id) REFERENCES listings(id),
                        CONSTRAINT fk_order_buyer   FOREIGN KEY (buyer_id)   REFERENCES users(id)
);

CREATE TABLE payments (
                          id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
                          order_id            BIGINT NOT NULL UNIQUE,
                          amount              DECIMAL(12,2) NOT NULL,
                          status              VARCHAR(30) NOT NULL,
                          provider_reference  VARCHAR(190) NOT NULL UNIQUE,
                          idempotency_key     VARCHAR(190) NOT NULL UNIQUE,
                          paid_at             TIMESTAMP NULL,
                          CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders(id)
);

CREATE TABLE reviews (
                         id           BIGINT PRIMARY KEY AUTO_INCREMENT,
                         order_id     BIGINT NOT NULL UNIQUE,
                         reviewer_id  BIGINT NOT NULL,
                         reviewee_id  BIGINT NOT NULL,
                         rating       TINYINT NOT NULL,
                         comment      TEXT,
                         created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                             ON UPDATE CURRENT_TIMESTAMP,
                         CONSTRAINT fk_review_order    FOREIGN KEY (order_id)    REFERENCES orders(id),
                         CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id),
                         CONSTRAINT fk_review_reviewee FOREIGN KEY (reviewee_id) REFERENCES users(id),
                         CONSTRAINT chk_review_rating  CHECK (rating BETWEEN 1 AND 5),
                         INDEX idx_review_reviewee (reviewee_id, created_at)
);

CREATE TABLE notifications (
                               id         BIGINT PRIMARY KEY AUTO_INCREMENT,
                               user_id    BIGINT NOT NULL,
                               type       VARCHAR(50) NOT NULL,
                               title      VARCHAR(160) NOT NULL,
                               body       TEXT,
                               is_read    BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id),
                               INDEX idx_notification_user (user_id, is_read, created_at)
);