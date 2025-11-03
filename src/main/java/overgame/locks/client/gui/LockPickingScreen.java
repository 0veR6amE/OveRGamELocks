package overgame.locks.client.gui;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import overgame.locks.OvergameLocks;
import overgame.locks.client.gui.sprite.SpringSprite;
import overgame.locks.client.gui.sprite.Sprite;
import overgame.locks.client.gui.sprite.TextureInfo;
import overgame.locks.client.gui.sprite.action.*;
import overgame.locks.init.ModNetwork;
import overgame.locks.network.toserver.LockpickPinAttemptPacket;
import overgame.locks.container.LockPickingContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;

@OnlyIn(Dist.CLIENT)
public class LockPickingScreen extends AbstractContainerScreen<LockPickingContainer> {
    public static final Component HINT = Component.translatable(OvergameLocks.MODID + ".gui.lockpicking.open");

    public final TextureInfo
            FRONT_WALL_TEX = new TextureInfo(6, 0, 4, 60, 48, 80, this.lockTex),
            COLUMN_TEX = new TextureInfo(10, 0, 8, 60, 48, 80, this.lockTex),
            INNER_WALL_TEX = new TextureInfo(18, 0, 4, 60, 48, 80, this.lockTex),
            BACK_WALL_TEX = new TextureInfo(22, 0, 4, 60, 48, 80, this.lockTex),
            HANDLE_TEX = new TextureInfo(26, 0, 19, 73, 48, 80, this.lockTex),
            UPPER_PIN_TEX = new TextureInfo(0, 0, 6, 8, 48, 80, this.lockTex),
            LOCK_PICK_TEX = new TextureInfo(0, 0, 160, 12, 160, 16, this.pickTex);

    public final TextureInfo[] PIN_TUMBLER_TEX = new TextureInfo[]{
            new TextureInfo(0, 8, 6, 11, 48, 80, this.lockTex),
            new TextureInfo(0, 19, 6, 13, 48, 80, this.lockTex),
            new TextureInfo(0, 32, 6, 15, 48, 80, this.lockTex)
    };

    public final TextureInfo[] SPRING_TEX = new TextureInfo[]{
            new TextureInfo(0, 57, 6, 23, 48, 80, this.lockTex),
            new TextureInfo(6, 60, 6, 20, 48, 80, this.lockTex),
            new TextureInfo(12, 64, 6, 16, 48, 80, this.lockTex),
            new TextureInfo(18, 69, 6, 11, 48, 80, this.lockTex),
            new TextureInfo(24, 73, 6, 7, 48, 80, this.lockTex)
    };

    protected ResourceLocation lockTex;
    protected ResourceLocation pickTex;

    protected Collection<Sprite> sprites;
    protected Sprite lockPick, leftPickPart, rightPickPart;
    protected Sprite[] pinTumblers, upperPins, springs;

    public final BiConsumer<IAction<Sprite>, Sprite> unfreezeCb = (action, sprite) -> this.frozen = false;
    public final BiConsumer<IAction<Sprite>, Sprite> resetPickCb = (action, sprite) -> this.resetPick();

    public final int pinCount;
    public final boolean[] unlockedPins;
    public final InteractionHand hand;

    protected int currentPin;
    protected boolean frozen = true;

    public LockPickingScreen(LockPickingContainer cont, Inventory inv, Component title) {
        super(cont, inv, title);
        this.pinCount = cont.lockData.getPinCount();
        this.unlockedPins = new boolean[this.pinCount];
        this.hand = cont.hand;

        // Получаем текстуры для замка и отмычки
        this.lockTex = getLockTexture();
        this.pickTex = getPickTexture();

        // Настраиваем размеры интерфейса
        this.imageWidth = (FRONT_WALL_TEX.width + this.pinCount * (COLUMN_TEX.width + INNER_WALL_TEX.width)) * 2;
        this.imageHeight = HANDLE_TEX.height * 2;

        // Инициализируем спрайты
        this.sprites = new ArrayDeque<>(this.pinCount * 3 + 4);
        this.pinTumblers = new Sprite[this.pinCount];
        this.upperPins = new Sprite[this.pinCount];
        this.springs = new Sprite[this.pinCount];

        // Создаем пины
        for (int a = 0; a < this.pinCount; ++a) {
            int r = ThreadLocalRandom.current().nextInt(3);
            this.pinTumblers[a] = this.addSprite(new Sprite(PIN_TUMBLER_TEX[r])
                    .position(FRONT_WALL_TEX.width + 1 + a * (COLUMN_TEX.width + INNER_WALL_TEX.width),
                            43 - PIN_TUMBLER_TEX[r].height));

            this.upperPins[a] = new Sprite(UPPER_PIN_TEX)
                    .position(FRONT_WALL_TEX.width + 1 + a * (COLUMN_TEX.width + INNER_WALL_TEX.width),
                            43 - PIN_TUMBLER_TEX[r].height - UPPER_PIN_TEX.height);

            this.springs[a] = this.addSprite(new SpringSprite(SPRING_TEX, this.upperPins[a])
                    .position(FRONT_WALL_TEX.width + 1 + a * (COLUMN_TEX.width + INNER_WALL_TEX.width), 3));

            this.addSprite(this.upperPins[a]);
        }

        // Создаем отмычку
        this.lockPick = this.addSprite(new Sprite(LOCK_PICK_TEX)
                .position(0f, -4 + COLUMN_TEX.height - LOCK_PICK_TEX.height));

        this.resetPick();

        // Части отмычки для анимации поломки
        this.rightPickPart = this.addSprite(new Sprite(new TextureInfo(0, 0, 0, 12, 160, 16, this.pickTex))
                .position(-10f, this.lockPick.posY).alpha(0f));

        this.leftPickPart = this.addSprite(new Sprite(new TextureInfo(0, 0, 0, 12, 160, 16, this.pickTex))
                .position(0f, this.lockPick.posY).rotation(-24.5f, -10f, this.lockPick.posY + 13f).alpha(0f));
    }

    // Получаем текстуру замка на основе сложности
    protected ResourceLocation getLockTexture() {
        float complexity = getMenu().lockComplexity;
        if (complexity > 0.8f) {
            return new ResourceLocation(OvergameLocks.MODID, "textures/gui/diamond_lock.png");
        } else if (complexity > 0.5f) {
            return new ResourceLocation(OvergameLocks.MODID, "textures/gui/iron_lock.png");
        } else {
            return new ResourceLocation(OvergameLocks.MODID, "textures/gui/wood_lock.png");
        }
    }

    // Получаем текстуру отмычки
    protected ResourceLocation getPickTexture() {
        ItemStack pickStack = Minecraft.getInstance().player.getItemInHand(hand);
        return new ResourceLocation(OvergameLocks.MODID, "textures/gui/steel_lock_pick.png");
    }

    public Sprite addSprite(Sprite sprite) {
        this.sprites.add(sprite);
        return sprite;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        float pt = this.minecraft.getFrameTime();
        int cornerX = (this.width - this.imageWidth) / 2;
        int cornerY = (this.height - this.imageHeight) / 2;

        PoseStack mtx = guiGraphics.pose();
        mtx.pushPose();
        mtx.translate(cornerX, cornerY, 0f);
        mtx.scale(2f, 2f, 2f);

        // Рисуем основу замка
        FRONT_WALL_TEX.draw(guiGraphics, 0f, 0f, 1f, this.lockTex);

        for (int a = 0; a < this.pinCount; ++a) {
            COLUMN_TEX.draw(guiGraphics, FRONT_WALL_TEX.width + a * (COLUMN_TEX.width + INNER_WALL_TEX.width), 0f, 1f, this.lockTex);
            if (a != this.pinCount - 1)
                INNER_WALL_TEX.draw(guiGraphics, FRONT_WALL_TEX.width + COLUMN_TEX.width + a * (COLUMN_TEX.width + INNER_WALL_TEX.width), 0f, 1f, this.lockTex);
        }

        BACK_WALL_TEX.draw(guiGraphics, this.pinCount * (COLUMN_TEX.width + INNER_WALL_TEX.width), 0f, 1f, this.lockTex);
        HANDLE_TEX.draw(guiGraphics, BACK_WALL_TEX.width + this.pinCount * (COLUMN_TEX.width + INNER_WALL_TEX.width), 2f, 1f, this.lockTex);

        // Рисуем спрайты
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

        for (Sprite sprite : this.sprites) {
            if (sprite == this.lockPick || sprite == this.rightPickPart || sprite == this.leftPickPart) {
                sprite.draw(guiGraphics, pt, this.pickTex);
            } else {
                sprite.draw(guiGraphics, pt, this.lockTex);
            }
        }

        mtx.popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // Без тени
        guiGraphics.drawString(this.font, this.title, 0, -this.font.lineHeight, 0xffffff);
        if (getMenu().isOpen()) {
            guiGraphics.drawString(this.font, HINT, (this.imageWidth - this.font.width(HINT)) / 2, this.imageHeight + 10, 0xffffff);
        }

        // Отображаем прогресс
        String progress = (getMenu().currentPinIndex) + "/" + pinCount;
        guiGraphics.drawString(this.font, progress, this.imageWidth - this.font.width(progress) - 5, 5, 0xFFFFFF);

        // ОТЛАДКА ПОЗИЦИИ
        int selectedPin = getSelectedPin();
        int pickPosition = getCurrentPickPosition();
        String debugInfo = "Pin: " + selectedPin + " | Position: " + pickPosition;
        guiGraphics.drawString(this.font, debugInfo, 5, this.imageHeight - 40, 0xFFFF00);

        // Отображаем правильные позиции для отладки (временно)
        if (minecraft.player.isCreative()) {
            for (int i = 0; i < pinCount; i++) {
                if (!unlockedPins[i]) {
                    String correctPos = "Pin " + i + " correct: " + getMenu().lockData.getPinPositions()[i];
                    guiGraphics.drawString(this.font, correctPos, this.imageWidth - 100, 20 + i * 10, 0x00FF00);
                }
            }
        }

    }

    @Override
    public void containerTick() {
        super.containerTick();
        for (Sprite sprite : this.sprites)
            sprite.update();
        if (!this.frozen)
            this.boundLockPick();
        this.updatePickParts();
    }

    protected void updatePickParts() {
        this.rightPickPart.posY = this.lockPick.posY;
        this.rightPickPart.tex.width = 10 + (int) this.lockPick.posX + this.lockPick.tex.width;
        this.rightPickPart.tex.startX = this.rightPickPart.tex.canvasWidth - this.rightPickPart.tex.width;

        this.leftPickPart.posY = this.lockPick.posY;
        this.leftPickPart.tex.width = this.rightPickPart.tex.startX;
        this.leftPickPart.posX = -10 - this.leftPickPart.tex.width;
    }

    protected void boundLockPick() {
        this.lockPick.posX = 10 - LOCK_PICK_TEX.width + Mth.clamp(
                this.lockPick.posX - 10 + LOCK_PICK_TEX.width,
                0,
                (this.pinCount - 1) * (COLUMN_TEX.width + INNER_WALL_TEX.width)
        );
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifier) {
        if (this.frozen)
            return super.keyPressed(key, scan, modifier);
        if (key == this.minecraft.options.keyLeft.getKey().getValue())
            this.lockPick.speedX = -4;
        else if (key == this.minecraft.options.keyRight.getKey().getValue())
            this.lockPick.speedX = 4;
        else if (key == this.minecraft.options.keyUp.getKey().getValue() && !this.lockPick.isExecuting() && this.pullPin(this.getSelectedPin()))
            this.lockPick.execute(MoveAction.at(0f, -2.5f).time(3), MoveAction.at(0f, 2.5f).time(3));

        return super.keyPressed(key, scan, modifier);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifier) {
        if (this.frozen)
            return super.keyReleased(key, scan, modifier);
        if (key == this.minecraft.options.keyLeft.getKey().getValue() || key == this.minecraft.options.keyRight.getKey().getValue())
            this.lockPick.speedX = 0;
        return super.keyReleased(key, scan, modifier);
    }

//    protected int getSelectedPin() {
//        return (int) ((this.lockPick.posX - 10 + LOCK_PICK_TEX.width) / (this.COLUMN_TEX.width + this.INNER_WALL_TEX.width) + 0.5f);
//    }
//    protected int getSelectedPin() {
//        // Правильное вычисление выбранного пина
//        float totalWidth = (this.pinCount - 1) * (COLUMN_TEX.width + INNER_WALL_TEX.width);
//        float relativePos = this.lockPick.posX + LOCK_PICK_TEX.width - 10; // Учитываем смещение
//
//        // Нормализуем позицию от 0 до pinCount-1
//        float normalized = relativePos / totalWidth;
//        int pin = Mth.clamp((int)(normalized * pinCount), 0, pinCount - 1);
//
//        System.out.println("Selected pin calculation:");
//        System.out.println("LockPick X: " + this.lockPick.posX + ", Width: " + LOCK_PICK_TEX.width);
//        System.out.println("Relative pos: " + relativePos + " / " + totalWidth);
//        System.out.println("Normalized: " + normalized + ", Result pin: " + pin);
//
//        return pin;
//    }

    protected int getSelectedPin() {
        // Правильное вычисление выбранного пина
        float totalWidth = this.pinCount * (COLUMN_TEX.width + INNER_WALL_TEX.width);
        float relativePos = this.lockPick.posX + LOCK_PICK_TEX.width - 10 - FRONT_WALL_TEX.width;

        // Нормализуем позицию от 0 до pinCount-1
        float normalized = relativePos / totalWidth;
        int pin = Mth.clamp((int)(normalized * pinCount), 0, pinCount - 1);

        System.out.println("Selected pin calculation:");
        System.out.println("LockPick X: " + this.lockPick.posX + ", Width: " + LOCK_PICK_TEX.width);
        System.out.println("Relative pos: " + relativePos + " / " + totalWidth);
        System.out.println("Normalized: " + normalized + ", Result pin: " + pin);

        return pin;
    }



//    protected boolean pullPin(int pin) {
//        System.out.println("=== PULL PIN CLIENT ===");
//        System.out.println("Requested pin: " + pin + ", Current pin: " + getMenu().currentPinIndex);
//        if (this.unlockedPins[pin] || pin >= pinCount){
//            System.out.println("Pin already unlocked or out of bounds");
//            return false;}
//        this.currentPin = pin;
//
//        // Отправляем пакет на сервер с попыткой взлома
//        int attemptedPosition = getCurrentPickPosition(); // Нужно определить позицию отмычки
//        System.out.println("Sending attempt to server - Position: " + attemptedPosition);
//        ModNetwork.MAIN.sendToServer(new LockpickPinAttemptPacket(
//                this.getMenu().containerId,
//                pin,
//                attemptedPosition
//        ));
//        return true;
//    }

//    protected int getCurrentPickPosition() {
//        // Преобразуем позицию отмычки в значение от 0 до 9
//        float normalizedPos = (this.lockPick.posX - 10 + LOCK_PICK_TEX.width) /
//                ((this.pinCount - 1) * (COLUMN_TEX.width + INNER_WALL_TEX.width));
//        return Mth.clamp((int)(normalizedPos * 10), 0, 9);
//    }
//
//    protected boolean pullPin(int pin) {
//        System.out.println("=== PULL PIN CLIENT ===");
//        System.out.println("Requested pin: " + pin + ", Current pin: " + getMenu().currentPinIndex);
//        System.out.println("Frozen: " + this.frozen);
//
//        // Защита от повторных запросов пока ждем ответа
//        if (this.frozen) {
//            System.out.println("Already waiting for server response - ignoring input");
//            return false;
//        }
//
//        // ВАЖНО: Используем currentPinIndex из контейнера, а не локальную переменную
//        int currentPin = getMenu().currentPinIndex;
//
//        // Проверяем что пытаемся взломать именно текущий пин
//        if (pin != currentPin) {
//            System.out.println("WRONG PIN INDEX - Expected: " + currentPin + ", Got: " + pin);
//            return false;
//        }
//
//        if (this.unlockedPins[pin] || pin >= pinCount) {
//            System.out.println("Pin already unlocked or out of bounds");
//            return false;
//        }
//
//        this.currentPin = pin;
//
//        // Отправляем пакет на сервер с попыткой взлома
//        int attemptedPosition = getCurrentPickPosition();
//        System.out.println("Sending attempt to server - Pin: " + pin + ", Position: " + attemptedPosition);
//
//        ModNetwork.MAIN.sendToServer(new LockpickPinAttemptPacket(
//                this.getMenu().containerId,
//                pin,
//                attemptedPosition
//        ));
//
//        // Блокируем дальнейшие действия до получения ответа
//        this.frozen = true;
//        System.out.println("Controls frozen waiting for server response");
//        return true;
//    }

    protected boolean pullPin(int pin) {
        System.out.println("=== PULL PIN CLIENT ===");
        System.out.println("Requested pin: " + pin + ", All pins: " + pinCount);
        System.out.println("Frozen: " + this.frozen);

        // Защита от повторных запросов пока ждем ответа
        if (this.frozen) {
            System.out.println("Already waiting for server response - ignoring input");
            return false;
        }

        // ПРОСТАЯ ПРОВЕРКА - любой пин в пределах и не разблокирован
        if (pin < 0 || pin >= pinCount) {
            System.out.println("Pin out of bounds");
            return false;
        }

        if (this.unlockedPins[pin]) {
            System.out.println("Pin already unlocked");
            return false;
        }

        this.currentPin = pin;

        // Отправляем пакет на сервер с попыткой взлома
        int attemptedPosition = getCurrentPickPosition();
        System.out.println("Sending attempt to server - Pin: " + pin + ", Position: " + attemptedPosition);

        ModNetwork.MAIN.sendToServer(new LockpickPinAttemptPacket(
                this.getMenu().containerId,
                pin,
                attemptedPosition
        ));

        // Блокируем дальнейшие действия до получения ответа
        this.frozen = true;
        System.out.println("Controls frozen waiting for server response");
        return true;
    }

//    protected int getCurrentPickPosition() {
//        // Вычисляем точную позицию внутри выбранного пина (0-9)
//        float totalWidth = COLUMN_TEX.width + INNER_WALL_TEX.width; // Ширина одного пина
//        float relativePos = this.lockPick.posX + LOCK_PICK_TEX.width - 10; // Общая позиция
//
//        // Находим позицию внутри текущего пина
//        int selectedPin = getSelectedPin();
//        float pinStartX = FRONT_WALL_TEX.width + selectedPin * (COLUMN_TEX.width + INNER_WALL_TEX.width);
//        float posInPin = relativePos - pinStartX;
//
//        // Нормализуем от 0 до 9
//        float normalized = posInPin / totalWidth;
//        int position = Mth.clamp((int)(normalized * 10), 0, 9);
//
//        System.out.println("Pick position in pin " + selectedPin + ":");
//        System.out.println("Pin start X: " + pinStartX + ", Pos in pin: " + posInPin);
//        System.out.println("Normalized: " + normalized + ", Result: " + position);
//
//        return position;
//    }

    protected int getCurrentPickPosition() {
        // Вычисляем точную позицию внутри выбранного пина (0-9)
        float totalPinWidth = COLUMN_TEX.width + INNER_WALL_TEX.width; // Ширина одного пина
        float relativePos = this.lockPick.posX + LOCK_PICK_TEX.width - 10; // Общая позиция

        // Находим позицию внутри текущего пина
        int selectedPin = getSelectedPin();
        float pinStartX = FRONT_WALL_TEX.width + selectedPin * totalPinWidth;
        float posInPin = relativePos - pinStartX;

        // Нормализуем от 0 до 9 (позиция внутри пина)
        float normalized = posInPin / totalPinWidth;
        int position = Mth.clamp((int)(normalized * 10), 0, 9);

        System.out.println("Pick position in pin " + selectedPin + ":");
        System.out.println("LockPick X: " + this.lockPick.posX);
        System.out.println("Relative pos: " + relativePos);
        System.out.println("Pin start X: " + pinStartX + ", Pos in pin: " + posInPin);
        System.out.println("Normalized: " + normalized + ", Result: " + position);

        return position;
    }

    // Обработка результата взлома от сервера
    public void handlePinResult(int pinIndex, boolean correct, boolean reset, boolean pickBroken, int newPinIndex) {
        System.out.println("=== SCREEN HANDLE PIN RESULT ===");
        System.out.println("Pin: " + pinIndex + ", Correct: " + correct + ", Reset: " + reset + ", Broken: " + pickBroken + ", New index: " + newPinIndex);

        // Обновляем состояние контейнера
        if (getMenu() != null) {
            getMenu().currentPinIndex = newPinIndex;
            System.out.println("Container currentPinIndex updated to: " + newPinIndex);
        }

        if (correct) {
            // Успешный взлом пина
            this.unlockedPins[pinIndex] = true;

            // Анимация успешного взлома пина
            if (pinIndex < pinTumblers.length && pinTumblers[pinIndex] != null) {
                this.pinTumblers[pinIndex].execute(
                        MoveAction.at(0f, -6f).time(10),
                        MoveAction.at(0f, 6f).time(10)
                );
            }

            if (pinIndex < upperPins.length && upperPins[pinIndex] != null) {
                this.upperPins[pinIndex].execute(
                        MoveAction.at(0f, -6f).time(10),
                        MoveAction.to(this.upperPins[pinIndex], this.upperPins[pinIndex].posX, 29, 15)
                );
            }

            System.out.println("Pin " + pinIndex + " animation started");

            // Разблокируем управление после анимации
            this.lockPick.execute(WaitAction.ticks(20).then((action, sprite) -> {
                this.frozen = false;
                System.out.println("Controls unfrozen after successful pin");
            }));

        } else {
            // Неудачная попытка
            if (pinIndex < pinTumblers.length && pinTumblers[pinIndex] != null) {
                this.pinTumblers[pinIndex].execute(
                        MoveAction.at(0f, -3f).time(5),
                        MoveAction.at(0f, 3f).time(5)
                );
            }

            System.out.println("Pin " + pinIndex + " failed attempt animation");

            // Разблокируем управление сразу для неудачных попыток (если отмычка не сломалась)
            if (!pickBroken) {
                this.lockPick.execute(WaitAction.ticks(10).then((action, sprite) -> {
                    this.frozen = false;
                    System.out.println("Controls unfrozen after failed attempt");
                }));
            }
        }

        if (reset) {
            System.out.println("Resetting all progress");
            this.resetSpeed();
            this.reset();
        }

        if (pickBroken) {
            System.out.println("Starting pick break animation");
            this.breakPickAnimation();
            // Управление останется заблокированным до завершения анимации поломки
        }
    }

    // Обработка результата взлома от сервера
//    public void handlePinResult(int pinIndex, boolean correct, boolean reset, boolean pickBroken, int newPinIndex) {
//        this.pinTumblers[pinIndex].execute(MoveAction.at(0f, -6f).time(2), MoveAction.at(0f, 6f).time(2));
//        this.upperPins[pinIndex].execute(MoveAction.at(0f, -6f).time(2));
//
//        if (correct) {
//            this.unlockedPins[pinIndex] = true;
//            this.upperPins[pinIndex].execute(MoveAction.to(this.upperPins[pinIndex], this.upperPins[pinIndex].posX, 29, 2));
//        } else {
//            this.upperPins[pinIndex].execute(MoveAction.at(0f, 6f).time(2));
//        }
//
//        if (reset) {
//            this.resetSpeed();
//            this.reset();
//        }
//
//        if (pickBroken) {
//            this.breakPickAnimation();
//        }
//    }

    protected void breakPickAnimation() {
        // Анимация поломки отмычки
        this.lockPick.alpha(0f);
        this.rightPickPart.alpha(1f).execute(WaitAction.ticks(10), FadeAction.to(this.rightPickPart, 0f, 4));
        this.leftPickPart.alpha(1f).execute(WaitAction.ticks(10), FadeAction.to(this.leftPickPart, 0f, 4).then(resetPickCb));
        this.frozen = true;
    }

    public void reset() {
        for (int a = 0; a < this.unlockedPins.length; ++a) {
            if (this.unlockedPins[a]) {
                this.unlockedPins[a] = false;
                this.upperPins[a].execute(MoveAction.to(this.upperPins[a], this.upperPins[a].posX,
                        this.pinTumblers[a].posY - UPPER_PIN_TEX.height, 2));
            }
        }
    }

    public void resetPick() {
        this.pickTex = getPickTexture();
        this.lockPick.position(-22 - LOCK_PICK_TEX.width, this.lockPick.posY)
                .alpha(1f)
                .execute(AccelerateAction.to(32f, 0f, 4, false).then(unfreezeCb));
    }

    public void resetSpeed() {
        for (Sprite sprite : this.sprites) {
            sprite.speedX = 0;
            sprite.speedY = 0;
            sprite.rotSpeed = 0;
        }
    }
}