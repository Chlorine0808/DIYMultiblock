package chlorine.diymultiblock.core.energy.capability;

public interface EnergySource {

    int extract(int amount, boolean simulate);

    boolean canConnect();
}
