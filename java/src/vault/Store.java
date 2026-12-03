package vault;

import java.util.List;

/** Where assets and tickets are saved. PostgreSQL for real use, memory for demo mode. */
public interface Store {
    String name();
    List<Asset> loadAssets() throws VaultException;
    List<Ticket> loadTickets() throws VaultException;
    void insertAsset(Asset asset) throws VaultException;
    void updateAsset(Asset asset) throws VaultException;
    void deleteAsset(String assetId) throws VaultException;
    /** Saves a new ticket and returns the id given to it. */
    int insertTicket(Ticket ticket) throws VaultException;
    void updateTicket(Ticket ticket) throws VaultException;
}
