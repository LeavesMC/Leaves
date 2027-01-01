package org.leavesmc.leaves.profile;

import com.destroystokyo.paper.profile.PaperServicesDiscoveryService;
import com.mojang.authlib.Environment;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.services.response.discovery.DiscoveryResponse;

import java.net.Proxy;
import java.util.function.Supplier;

public class LeavesAuthenticationService extends PaperServicesDiscoveryService {

    public LeavesAuthenticationService(Proxy proxy, boolean servicesKeySetEnabled, Supplier<DiscoveryResponse> discoverySupplier) {
        super(proxy, servicesKeySetEnabled, discoverySupplier);
    }

    public static LeavesAuthenticationService create(Proxy proxy) {
        return create(proxy, true, determineEnvironment());
    }

    public static LeavesAuthenticationService create(Proxy proxy, boolean servicesKeySetEnabled) {
        return create(proxy, servicesKeySetEnabled, determineEnvironment());
    }

    public static LeavesAuthenticationService create(Proxy proxy, boolean servicesKeySetEnabled, Environment environment) {
        return new LeavesAuthenticationService(proxy, servicesKeySetEnabled, createDiscoverySupplier(proxy, environment));
    }

    @Override
    public SessionService createMinecraftSessionService() {
        return new LeavesMinecraftSessionService(this.getServicesKeySet(), this.getProxy(), this);
    }
}
