

package pryaniki.modules.impl.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.render.worldparticles.Particle;
import pryaniki.modules.impl.render.worldparticles.ParticleSpawner;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.timer.StopWatch;

public class WorldParticles
extends ModuleStructure {
    private final List<Particle> particles = new ArrayList<Particle>();
    private final StopWatch timer = new StopWatch();
    private Vec3d lastPlayerPos = Vec3d.ZERO;
    private Vec3d playerVelocity = Vec3d.ZERO;
    private double playerSpeed = 0.0;
    public SelectSetting mode = new SelectSetting("Режим", "Тип частиц").value("3D Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка", "Звезда", "Звезда 2", "Треугольник", "Свечение", "Рандом").selected("Звезда");
    public SliderSettings cubeCount = new SliderSettings("Количество", "Количество частиц").range(10.0f, 500.0f).setValue(100.0f);
    public SliderSettings lifeTime = new SliderSettings("Время жизни", "Время жизни (сек)").range(2.0f, 60.0f).setValue(10.0f);
    public SliderSettings size = new SliderSettings("Размер", "Размер частиц").range(0.1f, 1.5f).setValue(1.5f);
    public SliderSettings glowSize = new SliderSettings("Свечение", "Размер свечения").range(0.1f, 5.0f).setValue(3.0f);
    public BooleanSetting physics = new BooleanSetting("Физика", "Частицы падают вниз").setValue(false);
    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", "Каждая частица имеет случайный цвет").setValue(false);
    public BooleanSetting whiteOnSpawn = new BooleanSetting("Белые при спавне", "Частицы белые при появлении и плавно меняют цвет").setValue(true);
    public BooleanSetting whiteCenter = new BooleanSetting("Белый центр", "Белый центр у текстурных частиц").setValue(false).visible(() -> !this.mode.getSelected().equals("3D Кубы"));
    public ColorSetting cubeColor = new ColorSetting("Цвет", "Цвет частиц").value(-7773880).visible(() -> !this.randomColor.isValue());

    private int getThemeColor() {
        Hud hud = Hud.getInstance();
        return hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
    }

    public static WorldParticles getInstance() {
        return Instance.get(WorldParticles.class);
    }

    public WorldParticles() {
        super("WorldParticles", "Летающие частицы в мире", ModuleCategory.RENDER);
        this.settings(this.mode, this.cubeCount, this.lifeTime, this.size, this.glowSize, this.physics, this.randomColor, this.whiteOnSpawn, this.whiteCenter);
    }

    @Override
    public void deactivate() {
        this.particles.clear();
        this.lastPlayerPos = Vec3d.ZERO;
        this.playerVelocity = Vec3d.ZERO;
        this.playerSpeed = 0.0;
    }

    private Particle.ParticleType getParticleType() {
        String selected;
        return switch (selected = this.mode.getSelected()) {
            case "3D Кубы" -> Particle.ParticleType.CUBE_3D;
            case "Корона" -> Particle.ParticleType.CROWN;
            case "Куб" -> Particle.ParticleType.CUBE_BLAST;
            case "Доллар" -> Particle.ParticleType.DOLLAR;
            case "Сердце" -> Particle.ParticleType.HEART;
            case "Молния" -> Particle.ParticleType.LIGHTNING;
            case "Линия" -> Particle.ParticleType.LINE;
            case "Ромб" -> Particle.ParticleType.RHOMBUS;
            case "Снежинка" -> Particle.ParticleType.SNOWFLAKE;
            case "Звезда" -> Particle.ParticleType.STAR;
            case "Звезда 2" -> Particle.ParticleType.STAR_ALT;
            case "Треугольник" -> Particle.ParticleType.TRIANGLE;
            case "Свечение" -> Particle.ParticleType.GLOW;
            case "Рандом" -> Particle.ParticleType.RANDOM;
            default -> Particle.ParticleType.CUBE_3D;
        };
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (WorldParticles.mc.player == null || WorldParticles.mc.world == null) {
            return;
        }
        Vec3d currentPos = WorldParticles.mc.player.getEntityPos();
        if (this.lastPlayerPos != Vec3d.ZERO) {
            this.playerVelocity = currentPos.subtract(this.lastPlayerPos);
            this.playerSpeed = this.playerVelocity.horizontalLength();
        }
        this.lastPlayerPos = currentPos;
        double despawnDistSq = ParticleSpawner.getDespawnDistanceSquared();
        for (Particle p : this.particles) {
            double distSq;
            if (p.isFadingOut() || !((distSq = p.getHorizontalDistanceSquaredTo(currentPos)) > despawnDistSq)) continue;
            p.startFadeOut();
        }
        int actualDelay = ParticleSpawner.calculateSpawnDelay(this.playerSpeed);
        if ((float)this.particles.size() < this.cubeCount.getValue() && this.timer.finished(actualDelay)) {
            int spawnCount = ParticleSpawner.calculateSpawnCount(this.playerSpeed, this.particles.size(), (int)this.cubeCount.getValue());
            long lifeTimeMs = (long)(this.lifeTime.getValue() * 1000.0f);
            Particle.ParticleType type = this.getParticleType();
            for (int i = 0; i < spawnCount && (float)this.particles.size() < this.cubeCount.getValue(); ++i) {
                Particle particle = ParticleSpawner.createParticle(currentPos, this.playerVelocity, this.playerSpeed, lifeTimeMs, type);
                particle.setPhysics(this.physics.isValue());
                particle.setSize(this.size.getValue());
                this.particles.add(particle);
            }
            this.timer.reset();
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (this.particles.isEmpty()) {
            return;
        }
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack matrices = e.getStack();
        Vec3d cameraPos = WorldParticles.mc.gameRenderer.getCamera().getCameraPos();
        long now = System.currentTimeMillis();
        float cameraYaw = WorldParticles.mc.gameRenderer.getCamera().getYaw();
        float cameraPitch = WorldParticles.mc.gameRenderer.getCamera().getPitch();
        float rotation = (float)(now % 9000L) / 9000.0f * 360.0f;
        int baseColor = this.getThemeColor();
        float glow = this.glowSize.getValue();
        boolean useRandomColor = this.randomColor.isValue();
        boolean useWhiteOnSpawn = this.whiteOnSpawn.isValue();
        boolean useWhiteCenter = this.whiteCenter.isValue();
        Iterator<Particle> iterator = this.particles.iterator();
        while (iterator.hasNext()) {
            Particle p = iterator.next();
            p.update(now);
            if (!p.shouldRemove()) continue;
            iterator.remove();
        }
        for (Particle p : this.particles) {
            double distSq = p.getDistanceSquaredTo(cameraPos);
            if (!(distSq < 22500.0)) continue;
            p.render(matrices, (VertexConsumerProvider)immediate, cameraPos, baseColor, rotation, cameraYaw, cameraPitch, glow, useRandomColor, useWhiteOnSpawn, useWhiteCenter);
        }
        immediate.draw();
    }
}


