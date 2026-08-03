package com.ucucraft.utils.modules.voice;

import com.ucucraft.utils.UcucraftUtils;
import com.ucucraft.utils.service.VoiceService;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EntitySoundPacketEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.LocationalSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.SoundPacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.LocationalSoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket;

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
    // Distorted opus bytes for the sender's most recent mic frame. Populated once per
    // frame in onMicrophonePacket, then substituted only into proximity-sourced
    // deliveries below, so group members keep hearing the clean original.
    private final Map<UUID, byte[]> lastDistortedOpus = new ConcurrentHashMap<>();
    private final AtomicBoolean firstPacket = new AtomicBoolean(false);
    private VoicechatServerApi api;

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
        this.api = (VoicechatServerApi) api;
        plugin.getLogger().info("[voice-invis] Voice Chat API initialized (id=" + getPluginId() + ").");
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophonePacket);
        registration.registerEvent(EntitySoundPacketEvent.class, this::onEntitySoundPacket);
        registration.registerEvent(LocationalSoundPacketEvent.class, this::onLocationalSoundPacket);
        registration.registerEvent(StaticSoundPacketEvent.class, this::onStaticSoundPacket);
        registration.registerEvent(PlayerDisconnectedEvent.class, this::onDisconnect);
        plugin.getLogger().info("[voice-invis] Registered voice packet listeners.");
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
                    + " -> " + (invisible ? "DISTORTING (proximity only)" : "passing through"));
        }
        if (!invisible) {
            lastDistortedOpus.remove(id);
            return;
        }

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
            voice.distort(id, pcm, start);
            counters.put(id, start + pcm.length);
            lastDistortedOpus.put(id, encoder.encode(pcm));
            // The original mic packet is left untouched here on purpose.
        } catch (Exception e) {
            plugin.getLogger().warning("[voice-invis] Distortion failed for " + id + ": " + e);
        }
    }

    /** Returns the cached distorted opus for this delivery, or null if it should stay clean. */
    private byte[] distortedFor(SoundPacketEvent<?> event) {
        VoiceService voice = plugin.voice();
        if (!voice.isActive()) return null;
        if (!SoundPacketEvent.SOURCE_PROXIMITY.equals(event.getSource())) return null;
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null) return null;
        ServerPlayer player = sender.getPlayer();
        if (player == null) return null;
        UUID id = player.getUuid();
        if (!voice.isInvisible(id)) return null;
        return lastDistortedOpus.get(id);
    }

    private void onEntitySoundPacket(EntitySoundPacketEvent event) {
        byte[] distorted = distortedFor(event);
        if (distorted == null) return;
        VoicechatConnection receiver = event.getReceiverConnection();
        if (receiver == null) return;
        EntitySoundPacket rebuilt = event.getPacket().entitySoundPacketBuilder()
                .opusEncodedData(distorted)
                .build();
        event.cancel();
        api.sendEntitySoundPacketTo(receiver, rebuilt);
    }

    private void onLocationalSoundPacket(LocationalSoundPacketEvent event) {
        byte[] distorted = distortedFor(event);
        if (distorted == null) return;
        VoicechatConnection receiver = event.getReceiverConnection();
        if (receiver == null) return;
        LocationalSoundPacket rebuilt = event.getPacket().locationalSoundPacketBuilder()
                .opusEncodedData(distorted)
                .build();
        event.cancel();
        api.sendLocationalSoundPacketTo(receiver, rebuilt);
    }

    private void onStaticSoundPacket(StaticSoundPacketEvent event) {
        byte[] distorted = distortedFor(event);
        if (distorted == null) return;
        VoicechatConnection receiver = event.getReceiverConnection();
        if (receiver == null) return;
        StaticSoundPacket rebuilt = event.getPacket().staticSoundPacketBuilder()
                .opusEncodedData(distorted)
                .build();
        event.cancel();
        api.sendStaticSoundPacketTo(receiver, rebuilt);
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
        lastDistortedOpus.remove(id);
        plugin.voice().clearState(id);
    }
}
