-- Share one current token per account; a new reset/invitation invalidates the previous link.
ALTER TABLE user_invitations ADD COLUMN purpose VARCHAR(20) NOT NULL DEFAULT 'INVITATION';
