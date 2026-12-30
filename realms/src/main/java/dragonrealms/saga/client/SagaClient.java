package dragonrealms.saga.client;

import dragonrealms.DragonRealms;
import dragonrealms.saga.SagaNet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** What only a client needs of the lives of people. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
public final class SagaClient {
    public SagaClient() {
        SagaNet.onSheet = SagaScreen::take;
    }
}
