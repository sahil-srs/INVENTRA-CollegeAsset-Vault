package vault;

/** Any error that should be shown to the user (validation problem or database failure). */
public class VaultException extends Exception {
    public VaultException(String message) { super(message); }
    public VaultException(String message, Throwable cause) { super(message, cause); }
}
