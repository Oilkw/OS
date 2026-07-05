

package pryaniki.modules.impl.render;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.AttackEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.render.particles.Particle3D;
import pryaniki.modules.impl.render.particles.TotemEmitter;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;

public class Particles
extends ModuleStructure {
    private final List<Particle3D> particles = new ArrayList<Particle3D>();
    private final List<TotemEmitter> totemEmitters = new ArrayList<TotemEmitter>();
    public SelectSetting mode = new SelectSetting("Режим", "Тип партиклов").value("Кубы", "Корона", "Куб", "Доллар", "Сердце", "Молния", "Линия", "Ромб", "Снежинка", "Звезда", "Звезда 2", "Треугольник", "Рандом").selected("Звезда");
    public SelectSetting glowMode = new SelectSetting("Свечение", "Тип эффекта свечения").value("Bloom", "Bloom Sample", "Оба").selected("Bloom Sample");
    public MultiSelectSetting triggers = new MultiSelectSetting("Триггеры", "Когда спавнить партиклы").value("Удар", "Тотем", "Ходьба", "Бросаемый предмет").selected("Удар", "Тотем", "Ходьба", "Бросаемый предмет");
    public SliderSettings amount = new SliderSettings("Количество", "Кол-во партиклов при ударе").range(10, 40).setValue(40.0f);
    public SliderSettings walkAmount = new SliderSettings("Кол-во при ходьбе", "Кол-во партиклов в секунду при ходьбе").range(10, 30).setValue(30.0f).visible(() -> this.triggers.isSelected("Ходьба"));
    public SliderSettings spread = new SliderSettings("Разброс", "Сила разброса частиц в стороны").range(0.5f, 3.0f).setValue(1.0f);
    public SliderSettings speed = new SliderSettings("Скорость", "Скорость движения частиц").range(0.1f, 3.0f).setValue(2.0f);
    public SliderSettings lifeTime = new SliderSettings("Время жизни", "Время жизни частиц в секундах").range(0.5f, 10.0f).setValue(2.5f);
    public SliderSettings size = new SliderSettings("Размер", "Размер частиц").range(0.1f, 1.0f).setValue(1.0f);
    public BooleanSetting randomColor = new BooleanSetting("Рандомный цвет", "Каждый партикл получает случайный цвет").setValue(false);
    public ColorSetting color = new ColorSetting("Цвет", "Цвет партиклов").value(-7773880).visible(() -> !this.randomColor.isValue());
    private static final float GLOW_SIZE = 7.5f;
    private static final int TOTEM_DURATION = 20;
    private static final float GRAVITY_STRENGTH = 0.04f;
    private static final int[] RANDOM_COLORS = new int[]{-65536, -33024, -256, -16711936, -16711681, -16776961, -7667457, -65281, -60269, -1, -16711809, -40121};
    private float walkParticleAccumulator = 0.0f;

    public static Particles getInstance() {
        return Instance.get(Particles.class);
    }

    public Particles() {
        super("Particles", "Custom particles system", ModuleCategory.RENDER);
        this.settings(this.mode, this.glowMode, this.triggers, this.amount, this.walkAmount, this.spread, this.speed, this.lifeTime, this.size, this.randomColor);
    }

    @Override
    public void deactivate() {
        this.particles.clear();
        this.totemEmitters.clear();
        this.walkParticleAccumulator = 0.0f;
    }

    private int getParticleColor() {
        if (this.randomColor.isValue()) {
            return RANDOM_COLORS[ThreadLocalRandom.current().nextInt(RANDOM_COLORS.length)];
        }
        Hud hud = Hud.getInstance();
        return hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
    }

    private float getGravity() {
        return 0.0040000007f;
    }

    private float getSpeedMultiplier() {
        return this.speed.getValue();
    }

    private Particle3D.ParticleMode getParticleMode() {
        String selected;
        return switch (selected = this.mode.getSelected()) {
            case "Кубы" -> Particle3D.ParticleMode.CUBES;
            case "Корона" -> Particle3D.ParticleMode.CROWN;
            case "Куб" -> Particle3D.ParticleMode.CUBE_BLAST;
            case "Доллар" -> Particle3D.ParticleMode.DOLLAR;
            case "Сердце" -> Particle3D.ParticleMode.HEART;
            case "Молния" -> Particle3D.ParticleMode.LIGHTNING;
            case "Линия" -> Particle3D.ParticleMode.LINE;
            case "Ромб" -> Particle3D.ParticleMode.RHOMBUS;
            case "Снежинка" -> Particle3D.ParticleMode.SNOWFLAKE;
            case "Звезда" -> Particle3D.ParticleMode.STAR;
            case "Звезда 2" -> Particle3D.ParticleMode.STAR_ALT;
            case "Треугольник" -> Particle3D.ParticleMode.TRIANGLE;
            case "Рандом" -> Particle3D.ParticleMode.RANDOM;
            default -> Particle3D.ParticleMode.CUBES;
        };
    }

    private Particle3D.GlowMode getGlowMode() {
        String selected;
        return switch (selected = this.glowMode.getSelected()) {
            case "Bloom" -> Particle3D.GlowMode.BLOOM;
            case "Bloom Sample" -> Particle3D.GlowMode.BLOOM_SAMPLE;
            case "Оба" -> Particle3D.GlowMode.BOTH;
            default -> Particle3D.GlowMode.BOTH;
        };
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (Particles.mc.player == null || Particles.mc.world == null) {
            return;
        }
        if (this.triggers.isSelected("Ходьба")) {
            this.handleWalkParticles();
        }
        if (this.triggers.isSelected("Бросаемый предмет")) {
            this.handleProjectileParticles();
        }
        Iterator<TotemEmitter> emitterIterator = this.totemEmitters.iterator();
        while (emitterIterator.hasNext()) {
            TotemEmitter emitter = emitterIterator.next();
            emitter.tick();
            if (emitter.isAlive()) {
                this.spawnTotemParticlesBurst(emitter.getEntity(), emitter.getProgress());
                continue;
            }
            emitterIterator.remove();
        }
        Iterator<Particle3D> iterator = this.particles.iterator();
        while (iterator.hasNext()) {
            Particle3D p = iterator.next();
            p.update();
            if (!p.isDead()) continue;
            iterator.remove();
        }
    }

    private void handleWalkParticles() {
        boolean isMoving;
        double velocitySq = Particles.mc.player.getVelocity().lengthSquared();
        boolean bl = isMoving = velocitySq > 1.0E-4 && !Particles.mc.player.isSneaking();
        if (!isMoving) {
            this.walkParticleAccumulator = 0.0f;
            return;
        }
        float particlesPerSecond = this.walkAmount.getValue();
        float particlesPerTick = particlesPerSecond / 20.0f;
        this.walkParticleAccumulator += particlesPerTick;
        int particlesToSpawn = (int)this.walkParticleAccumulator;
        this.walkParticleAccumulator -= (float)particlesToSpawn;
        if (particlesToSpawn <= 0) {
            return;
        }
        float yaw = Particles.mc.player.getYaw();
        double radian = Math.toRadians(yaw + 90.0f);
        double offsetX = Math.cos(radian) * 0.5;
        double offsetZ = Math.sin(radian) * 0.5;
        float spreadValue = this.spread.getValue() * 0.05f;
        float speedMult = this.getSpeedMultiplier();
        for (int i = 0; i < particlesToSpawn; ++i) {
            double px = Particles.mc.player.getX() - offsetX + (Math.random() - 0.5) * 0.3;
            double py = Particles.mc.player.getY() + 0.3 + Math.random() * ((double)Particles.mc.player.getHeight() - 0.3);
            double pz = Particles.mc.player.getZ() - offsetZ + (Math.random() - 0.5) * 0.3;
            Vec3d pos = new Vec3d(px, py, pz);
            double velX = (Math.random() - 0.5) * (double)spreadValue * (double)speedMult;
            double velY = (Math.random() - 0.5) * (double)spreadValue * 0.5 * (double)speedMult;
            double velZ = (Math.random() - 0.5) * (double)spreadValue * (double)speedMult;
            Vec3d velocity = new Vec3d(velX, velY, velZ);
            this.particles.add(new Particle3D(pos, velocity, this.getParticleColor(), this.size.getValue() * 0.6f, this.lifeTime.getValue() * 0.5f).setGravity(this.getGravity()).setVelocityMultiplier(0.99f).setMode(this.getParticleMode()).setGlowMode(this.getGlowMode()));
        }
    }

    private void handleProjectileParticles() {
        float spreadValue = this.spread.getValue() * 0.03f;
        float speedMult = this.getSpeedMultiplier();
        for (Entity entity : Particles.mc.world.getEntities()) {
            boolean isMoving;
            if (!(entity instanceof ThrownEntity) && !(entity instanceof ArrowEntity) && !(entity instanceof TridentEntity)) continue;
            ProjectileEntity projectile = (ProjectileEntity)entity;
            double prevX = projectile.lastX;
            double prevY = projectile.lastY;
            double prevZ = projectile.lastZ;
            double currentX = projectile.getX();
            double currentY = projectile.getY();
            double currentZ = projectile.getZ();
            boolean bl = isMoving = Math.abs(currentX - prevX) > 0.01 || Math.abs(currentY - prevY) > 0.01 || Math.abs(currentZ - prevZ) > 0.01;
            if (!isMoving && !(projectile.getVelocity().lengthSquared() > 0.01)) continue;
            for (int i = 0; i < 2; ++i) {
                double px = projectile.getX() + (Math.random() - 0.5) * 0.5;
                double py = projectile.getY() + Math.random() * (double)projectile.getHeight();
                double pz = projectile.getZ() + (Math.random() - 0.5) * 0.5;
                Vec3d pos = new Vec3d(px, py, pz);
                double velX = (Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult;
                double velY = (Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult;
                double velZ = (Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult;
                Vec3d velocity = new Vec3d(velX, velY, velZ);
                this.particles.add(new Particle3D(pos, velocity, this.getParticleColor(), this.size.getValue() * 0.5f, this.lifeTime.getValue() * 0.3f).setGravity(this.getGravity()).setVelocityMultiplier(0.99f).setMode(this.getParticleMode()).setGlowMode(this.getGlowMode()));
            }
        }
    }

    @EventHandler
    public void onAttack(AttackEvent e) {
        if (!this.triggers.isSelected("Удар") || e.getTarget() == null) {
            return;
        }
        Entity target = e.getTarget();
        float spreadValue = this.spread.getValue() * 0.15f;
        float speedMult = this.getSpeedMultiplier();
        int count = this.amount.getInt();
        for (int i = 0; i < count; ++i) {
            double px = target.getX();
            double py = target.getY() + Math.random() * (double)target.getHeight();
            double pz = target.getZ();
            Vec3d pos = new Vec3d(px, py, pz);
            Vec3d velocity = new Vec3d((Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult, (Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult, (Math.random() - 0.5) * 2.0 * (double)spreadValue * (double)speedMult);
            this.particles.add(new Particle3D(pos, velocity, this.getParticleColor(), this.size.getValue(), this.lifeTime.getValue()).setGravity(this.getGravity()).setVelocityMultiplier(0.99f).setMode(this.getParticleMode()).setGlowMode(this.getGlowMode()));
        }
    }

    public void onTotemPop(Entity entity) {
        if (!this.triggers.isSelected("Тотем")) {
            return;
        }
        this.totemEmitters.add(new TotemEmitter(entity, 20));
    }

    private void spawnTotemParticlesBurst(Entity entity, float progress) {
        if (entity == null || entity.isRemoved()) {
            return;
        }
        float spreadMultiplier = 1.0f - progress * 0.5f;
        float spreadValue = this.spread.getValue();
        float speedMult = this.getSpeedMultiplier();
        for (int i = 0; i < 4; ++i) {
            double f;
            double e;
            double d = Math.random() * 2.0 - 1.0;
            if (!(d * d + (e = Math.random() * 2.0 - 1.0) * e + (f = Math.random() * 2.0 - 1.0) * f <= 1.0)) continue;
            double px = entity.getX() + d * (double)entity.getWidth() * 0.5;
            double py = entity.getBodyY(0.5) + e * (double)entity.getHeight() * 0.5;
            double pz = entity.getZ() + f * (double)entity.getWidth() * 0.5;
            Vec3d pos = new Vec3d(px, py, pz);
            double velocityScale = (double)spreadValue * 0.18 * (double)spreadMultiplier * (double)speedMult;
            double initialUpward = Math.random() < 0.4 ? (0.15 + Math.random() * 0.2) * (double)speedMult : (0.03 + Math.random() * 0.07) * (double)speedMult;
            Vec3d velocity = new Vec3d(d * velocityScale, initialUpward, f * velocityScale);
            int[] totemColors = new int[]{-8586240, -10496, -13447886, -23296, -16711936, -5374161};
            int particleColor = totemColors[(int)(Math.random() * (double)totemColors.length)];
            this.particles.add(new Particle3D(pos, velocity, particleColor, this.size.getValue() * 0.8f, this.lifeTime.getValue() * 0.8f).setGravity(this.getGravity()).setVelocityMultiplier(0.98f).setMode(this.getParticleMode()).setGlowMode(this.getGlowMode()));
        }
    }

    @EventHandler
    public void onRender3D(WorldRenderEvent e) {
        if (this.particles.isEmpty()) {
            return;
        }
        MatrixStack stack = e.getStack();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        float partialTicks = e.getPartialTicks();
        for (Particle3D p : this.particles) {
            p.render(stack, (VertexConsumerProvider)immediate, 7.5f, partialTicks);
        }
        immediate.draw();
    }
}


