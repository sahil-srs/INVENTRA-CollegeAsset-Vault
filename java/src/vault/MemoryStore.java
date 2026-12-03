package vault;

import java.util.ArrayList;
import java.util.List;

/** Demo mode: keeps everything in memory (nothing is saved when the program closes). */
public class MemoryStore implements Store {
    private final List<Asset> assets = new ArrayList<>(SeedData.assets());
    private final List<Ticket> tickets = new ArrayList<>(SeedData.tickets());
    private int nextTicketId = 1004;

    @Override public String name() { return "Demo mode (no database)"; }
    @Override public List<Asset> loadAssets() { return new ArrayList<>(assets); }
    @Override public List<Ticket> loadTickets() { return new ArrayList<>(tickets); }

    @Override
    public void insertAsset(Asset asset) throws VaultException {
        for (Asset a : assets) {
            if (a.getId().equalsIgnoreCase(asset.getId())) {
                throw new VaultException("Asset " + asset.getId() + " already exists.");
            }
        }
        assets.add(asset);
    }

    @Override public void updateAsset(Asset asset) { /* same object is already updated */ }

    @Override
    public void deleteAsset(String assetId) {
        assets.removeIf(a -> a.getId().equalsIgnoreCase(assetId));
    }

    @Override
    public int insertTicket(Ticket ticket) {
        tickets.add(ticket);
        return nextTicketId++;
    }

    @Override public void updateTicket(Ticket ticket) { /* same object is already updated */ }
}
