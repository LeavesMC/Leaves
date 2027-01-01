package org.leavesmc.leaves.profile;

import com.destroystokyo.paper.profile.PaperMinecraftSessionService;
import com.destroystokyo.paper.profile.PaperServicesDiscoveryService;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.HttpDiscoveryService;
import com.mojang.authlib.exceptions.AuthenticationUnavailableException;
import com.mojang.authlib.exceptions.MinecraftClientException;
import com.mojang.authlib.minecraft.client.MinecraftClient;
import com.mojang.authlib.services.ProfileActionType;
import com.mojang.authlib.services.ProfileResult;
import com.mojang.authlib.services.ServicesKeySet;
import com.mojang.authlib.services.response.HasJoinedMinecraftServerResponse;
import com.mojang.authlib.services.response.ProfileAction;
import io.papermc.paper.profile.MutablePropertyMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.LeavesConfig;
import org.leavesmc.leaves.bot.ServerBot;

import java.net.InetAddress;
import java.net.Proxy;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class LeavesMinecraftSessionService extends PaperMinecraftSessionService {

    private final MinecraftClient leavesClient;

    protected LeavesMinecraftSessionService(ServicesKeySet keySet, Proxy authenticationService, PaperServicesDiscoveryService discoveryService) {
        super(keySet, authenticationService, discoveryService);
        this.leavesClient = MinecraftClient.unauthenticated(authenticationService);
    }

    private static List<URL> extraYggdrasilList = List.of();

    public static void initExtraYggdrasilList(List<String> extraYggdrasilServiceList) {
        List<URL> list = new ArrayList<>();
        for (String str : extraYggdrasilServiceList) {
            list.add(HttpDiscoveryService.constantURL(str + "/sessionserver/session/minecraft/hasJoined"));
        }
        extraYggdrasilList = Collections.unmodifiableList(list);
    }

    @Nullable
    @Override
    public ProfileResult hasJoinedServer(String profileName, String serverId, @Nullable InetAddress address) throws AuthenticationUnavailableException {
        ProfileResult result = super.hasJoinedServer(profileName, serverId, address); // mojang

        ServerPlayer player = MinecraftServer.getServer().getPlayerList().getPlayerByName(profileName);
        if (player != null && !(player instanceof ServerBot)) {
            return null; // if it has same name, return null
        }

        if (LeavesConfig.mics.yggdrasil.enable && result == null) {
            final Map<String, Object> arguments = new HashMap<>();
            arguments.put("username", profileName);
            arguments.put("serverId", serverId);

            if (address != null) {
                arguments.put("ip", address.getHostAddress());
            }

            NameAndId cache = null;
            if (LeavesConfig.mics.yggdrasil.loginProtect) {
                cache = MinecraftServer.getServer().services.nameToIdCache().getIfCached(profileName);
            }

            for (URL checkUrl : extraYggdrasilList) {
                URL url = HttpDiscoveryService.concatenateURL(checkUrl, HttpDiscoveryService.buildQuery(arguments));
                try {
                    final HasJoinedMinecraftServerResponse response = this.leavesClient.get(url, HasJoinedMinecraftServerResponse.class); // Leaves - use own client
                    if (response != null && response.id() != null) {
                        if (LeavesConfig.mics.yggdrasil.loginProtect && cache != null) {
                            if (!response.id().equals(cache.id())) {
                                continue;
                            }
                        }

                        final GameProfile result1 = new GameProfile(response.id(), profileName, new MutablePropertyMap());
                        if (response.properties() != null) {
                            result1.properties().putAll(response.properties());
                        }

                        final Set<ProfileActionType> profileActions = response.profileActions().stream()
                            .map(ProfileAction::type)
                            .collect(Collectors.toSet());
                        return new ProfileResult(result1, profileActions);
                    }
                } catch (final MinecraftClientException e) {
                    if (e.toAuthenticationException() instanceof final AuthenticationUnavailableException unavailable) {
                        throw unavailable;
                    }
                }
            }
        }
        return result;
    }
}
