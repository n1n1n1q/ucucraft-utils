package com.ucucraft.utils.modules.voice;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.service.VoiceService;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;


public final class VoiceIntegration implements VoicechatPlugin {

    private final UcucraftUtils plugin;
    private final Map<UUID, OpusDecoder> decoders = new ConcurrentHashMap<>();
    private final Map<UUID, OpusEncoder> encoders = new ConcurrentHashMap<>();
    private final Map<UUID, Long> counters = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastDebug = new ConcurrentHashMap<>();
    private final AtomicBoolean firstPacket = new AtomicBoolean(false);
    private VoicechatApi api;

    private VoiceIntegration(UcucraftUtils plugin) {
        this.plugin = plugin;
    }

    public static boolean register(UcucraftUtils plugin) {
        BukkitVoicechatService service =
                plugin.getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) return false;
        service.registerPlugin(new VoiceIntegration(plugin));
        return true;
    }

    @Override
    public String getPluginId() {
        return "ucucraftutils";
    }

    @Override
    public void initialize(VoicechatApi api) {
        this.api = api;
        plugin.getLogger().info("[voice-invis] Voice Chat API initialized (id=" + getPluginId() + ").");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onDisconnect);
        plugin.getLogger().info("[voice-invis] Registered MicrophonePacketEvent listener.");
    }

    private void onMicrophonePacket(MicrophonePacketEvent event) {
        VoiceService voice = plugin.voice();
        boolean debug = voice.isDebug();
        if (firstPacket.compareAndSet(false, true)) {
            plugin.getLogger().info("[voice-invis] First microphone packet received from Simple Voice Chat "
                    + "(the audio pipeline is reaching this plugin).");
        }
        if (!voice.isActive()) return;

        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null) {
            if (debug) plugin.getLogger().info("[voice-invis] Packet with no sender connection; skipping.");
            return;
        }
        ServerPlayer player = sender.getPlayer();
        if (player == null) {
            if (debug) plugin.getLogger().info("[voice-invis] Sender connection has no player; skipping.");
            return;
        }
        UUID id = player.getUuid();
        boolean invisible = voice.isInvisible(id);
        if (debug) {
            debugThrottled(id, "speaker=" + id + " invisible=" + invisible
                    + " -> " + (invisible ? "DISTORTING" : "passing through"));
        }
        if (!invisible) return;

        MicrophonePacket packet = event.getPacket();
        byte[] data = packet.getOpusEncodedData();
        if (data == null || data.length == 0) {
            if (debug) debugThrottled(id, "speaker=" + id + " empty opus data; skipping.");
            return;
        }

        try {
            OpusDecoder decoder = decoders.computeIfAbsent(id, k -> api.createDecoder());
            OpusEncoder encoder = encoders.computeIfAbsent(id, k -> api.createEncoder());
            short[] pcm = decoder.decode(data);
            long start = counters.getOrDefault(id, 0L);
            voice.distort(pcm, start);
            counters.put(id, start + pcm.length);
            packet.setOpusEncodedData(encoder.encode(pcm));
        } catch (Exception e) {
            plugin.getLogger().warning("[voice-invis] Distortion failed for " + id + ": " + e);
        }
    }

    private void debugThrottled(UUID id, String message) {
        long now = System.currentTimeMillis();
        Long last = lastDebug.get(id);
        if (last == null || now - last >= 1000L) {
            lastDebug.put(id, now);
            plugin.getLogger().info("[voice-invis] " + message);
        }
    }

    private void onDisconnect(PlayerDisconnectedEvent event) {
        UUID id = event.getPlayerUuid();
        OpusDecoder decoder = decoders.remove(id);
        if (decoder != null) decoder.close();
        OpusEncoder encoder = encoders.remove(id);
        if (encoder != null) encoder.close();
        counters.remove(id);
    }
}
