package com.termux.app.feenty;

import java.util.Random;

/**
 * The live artwork of the Pixel look: a night sky with twinkling stars and drifting clouds over
 * mountains and a forest, and an adventurer walking a path with a lantern. It is drawn into a low
 * resolution pixel buffer which the app scales up. Plain Java without Android classes, so that the
 * frames can also be rendered and looked at off the device.
 */
final class PixelWorld {

    /** Frames drawn each second. */
    static final int FRAMES_PER_SECOND = 12;

    private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
    /** The sky from the top down to the horizon. */
    private static final int[] SKY = {0xFF11112A, 0xFF151537, 0xFF1A1944, 0xFF201D51, 0xFF29235E,
        0xFF342A6B, 0xFF433276, 0xFF573A7E, 0xFF704282, 0xFF8F4C82, 0xFFB15A7D, 0xFFD46E74, 0xFFF08C68};

    private final int mWidth, mHeight, mGround;
    private final int[] mSky;
    private final int[] mStarX, mStarY, mStarPhase;
    private final Layer mFar, mNear, mForest, mPath;
    private final Sprite[] mClouds;
    private final int[] mCloudX, mCloudY, mCloudSpeed;

    /**
     * @param width  of the picture in art pixels
     * @param height of the picture in art pixels
     * @param ground the row the adventurer's path runs along
     */
    PixelWorld(int width, int height, int ground) {
        mWidth = Math.max(1, width);
        mHeight = Math.max(1, height);
        mGround = ground;
        Random random = new Random(7);

        mSky = sky();

        int stars = mWidth * Math.max(0, ground - 60) / 520;
        mStarX = new int[stars];
        mStarY = new int[stars];
        mStarPhase = new int[stars];
        for (int i = 0; i < stars; i++) {
            mStarX[i] = random.nextInt(mWidth);
            // Denser towards the top, where the sky is dark
            float y = random.nextFloat();
            mStarY[i] = (int) (y * y * (ground - 60));
            mStarPhase[i] = random.nextInt(1000);
        }

        mClouds = new Sprite[5];
        mCloudX = new int[mClouds.length];
        mCloudY = new int[mClouds.length];
        mCloudSpeed = new int[mClouds.length];
        float[] heights = {.22f, .36f, .50f, .62f, .74f};
        for (int i = 0; i < mClouds.length; i++) {
            boolean low = i >= 3;
            mClouds[i] = cloud(random, 26 + random.nextInt(26), low);
            mCloudX[i] = (int) ((i * .43f % 1f) * mWidth) - 10;
            mCloudY[i] = (int) (heights[i] * ground) + random.nextInt(8);
            mCloudSpeed[i] = low ? 2 : 1;
        }

        mFar = mountains(random, Math.max(300, mWidth + 48), 66, 22, 0xFF43356F, 0xFF382D62, 0xFFC9B6E8, 1);
        mNear = mountains(random, Math.max(320, mWidth + 64), 40, 14, 0xFF2F2A5C, 0xFF272350, 0, 2);
        mForest = forest(random, Math.max(380, mWidth + 96));
        mPath = path(random, Math.max(336, mWidth + 80));
    }

    /** Draw one frame. {@code out} holds width times height pixels. */
    void draw(int[] out, long frame) {
        System.arraycopy(mSky, 0, out, 0, mSky.length);
        stars(out, frame);
        shootingStar(out, frame);
        for (int i = 0; i < mClouds.length; i++) {
            Sprite cloud = mClouds[i];
            int span = mWidth + cloud.width;
            int x = (int) ((mCloudX[i] + cloud.width - frame * mCloudSpeed[i] / FRAMES_PER_SECOND) % span);
            if (x < 0) x += span;
            cloud.draw(this, out, x - cloud.width, mCloudY[i]);
        }
        mFar.draw(this, out, frame);
        mNear.draw(this, out, frame);
        mForest.draw(this, out, frame);
        mPath.draw(this, out, frame);

        int heroX = Math.round(mWidth * .24f);
        // The body rises a little on the passing steps
        int step = (int) (frame / 2 % 4);
        int heroY = mGround - 19 + (step % 2 == 1 ? -1 : 0);
        lanternGlow(out, heroX + 15, heroY + 15, frame);
        hero(out, heroX, heroY, step);
        wisp(out, heroX - 13, mGround - 26, frame);
        fireflies(out, frame);
    }

    // Sky

    private int[] sky() {
        int[] sky = new int[mWidth * mHeight];
        int horizon = Math.max(1, mGround - 52);
        for (int y = 0; y < mHeight; y++) {
            // Most of the sky stays dark for the text, the color gathers at the horizon
            float t = Math.min(1f, y / (float) horizon);
            float position = (float) Math.pow(t, 1.9) * (SKY.length - 1);
            int band = Math.min(SKY.length - 2, (int) position);
            float rest = position - band;
            for (int x = 0; x < mWidth; x++)
                sky[y * mWidth + x] = rest > (BAYER[y & 3][x & 3] + .5f) / 16f ? SKY[band + 1] : SKY[band];
        }

        // Full moon with a halo in steps. With the keyboard open on an upright phone there is little
        // sky, so the moon moves into the corner, out of the way of the text
        boolean little = mGround < 210 && mWidth < mGround * 1.3f;
        int moonX = little ? mWidth - 17 : Math.round(mWidth * .73f);
        int moonY = little ? 22 : Math.max(22, mGround - 142);
        int radius = little ? 10 : 17;
        for (int y = moonY - radius - 16; y <= moonY + radius + 16; y++) {
            for (int x = moonX - radius - 16; x <= moonX + radius + 16; x++) {
                if (x < 0 || x >= mWidth || y < 0 || y >= mHeight) continue;
                double distance = Math.hypot(x - moonX, y - moonY);
                int i = y * mWidth + x;
                if (distance <= radius) {
                    boolean shade = Math.hypot(x - moonX + 4, y - moonY + 4) > radius;
                    sky[i] = shade ? 0xFFE3CC92 : 0xFFFFF1C6;
                } else if (distance <= radius + 3) {
                    sky[i] = mix(sky[i], 0xFFCDB6E0, .34f);
                } else if (distance <= radius + 8) {
                    sky[i] = mix(sky[i], 0xFFCDB6E0, .18f);
                } else if (distance <= radius + 15 && BAYER[y & 3][x & 3] < 8) {
                    sky[i] = mix(sky[i], 0xFFCDB6E0, .12f);
                }
            }
        }
        int[][] craters = little ? new int[][]{{-4, -3, 2}, {3, 2, 3}, {-1, 6, 1}}
            : new int[][]{{-7, -5, 4}, {5, 3, 5}, {-2, 10, 2}, {8, -8, 2}, {-10, 6, 2}};
        for (int[] crater : craters)
            for (int y = -crater[2]; y <= crater[2]; y++)
                for (int x = -crater[2]; x <= crater[2]; x++) {
                    int px = moonX + crater[0] + x, py = moonY + crater[1] + y;
                    if (x * x + y * y > crater[2] * crater[2] || px < 0 || px >= mWidth || py < 0 || py >= mHeight)
                        continue;
                    sky[py * mWidth + px] = y + x < 0 ? 0xFFD3BC84 : 0xFFE8D59F;
                }
        return sky;
    }

    private void stars(int[] out, long frame) {
        for (int i = 0; i < mStarX.length; i++) {
            int twinkle = (int) ((frame / 2 + mStarPhase[i]) % 24);
            int color = twinkle < 3 ? 0xFF55527F : twinkle < 18 ? 0xFFB9B6E6 : 0xFFFFFFFF;
            set(out, mStarX[i], mStarY[i], color);
            // A few are big ones that flare
            if (mStarPhase[i] % 13 == 0 && twinkle >= 18) {
                set(out, mStarX[i] - 1, mStarY[i], 0xFF8E8AC4);
                set(out, mStarX[i] + 1, mStarY[i], 0xFF8E8AC4);
                set(out, mStarX[i], mStarY[i] - 1, 0xFF8E8AC4);
                set(out, mStarX[i], mStarY[i] + 1, 0xFF8E8AC4);
            }
        }
    }

    private void shootingStar(int[] out, long frame) {
        int every = 11 * FRAMES_PER_SECOND;
        int age = (int) (frame % every);
        if (age >= 14) return;
        Random random = new Random(frame / every + 3);
        int x = mWidth / 4 + random.nextInt(Math.max(1, mWidth * 3 / 4)) - age * 5;
        int y = 8 + random.nextInt(Math.max(1, mGround / 3)) + age * 2;
        for (int i = 0; i < 9; i++)
            blend(out, x + i * 5 / 3, y - i * 2 / 3, 0xFFFFF3C9, 1f - i / 9f);
        set(out, x - 1, y, 0xFFFFFFFF);
    }

    private static Sprite cloud(Random random, int width, boolean low) {
        int height = 11;
        Sprite cloud = new Sprite(width, height);
        int body = low ? 0xFF8A4F83 : 0xFF3D3470;
        int light = low ? 0xFFC9708A : 0xFF5C529A;
        int shade = low ? 0xFF6B3F75 : 0xFF2F2A5C;
        int puffs = 4 + width / 12;
        for (int p = 0; p < puffs; p++) {
            int cx = 5 + random.nextInt(Math.max(1, width - 10));
            // Taller in the middle
            int r = 2 + random.nextInt(3) + (Math.abs(cx - width / 2) < width / 5 ? 2 : 0);
            for (int y = -r; y <= r; y++)
                for (int x = -r; x <= r; x++)
                    if (x * x + y * y <= r * r) cloud.set(cx + x, height - 3 + y, body);
        }
        for (int x = 3; x < width - 3; x++)
            for (int y = height - 3; y < height - 1; y++) cloud.set(x, y, body);
        // Flat bottom, lit top
        for (int x = 0; x < width; x++) {
            for (int y = height - 1; y < height; y++) cloud.set(x, y, 0);
            for (int y = 0; y < height; y++) {
                if (cloud.get(x, y) == 0) continue;
                cloud.set(x, y, light);
                break;
            }
            if (cloud.get(x, height - 2) != 0) cloud.set(x, height - 2, shade);
        }
        return cloud;
    }

    // Scrolling layers

    private Layer mountains(Random random, int period, int base, int swing, int body, int shade, int snow,
                            int speed) {
        int[] high = new int[period];
        int x = 0, first = base, previous = base;
        boolean peak = true;
        int[] peaks = new int[period];
        int peakCount = 0;
        while (x < period) {
            int span = 14 + random.nextInt(18);
            if (x + span > period - 14) span = period - x;
            int next = x + span >= period ? first
                : peak ? base + random.nextInt(swing + 1) : base - random.nextInt(swing + 1);
            for (int i = 0; i < span; i++)
                high[x + i] = previous + (next - previous) * i / span + (random.nextInt(5) == 0 ? 1 : 0);
            if (peak && x + span < period) peaks[peakCount++] = x + span;
            x += span;
            previous = next;
            peak = !peak;
        }

        Layer layer = new Layer(period, base + swing + 30, mGround - base - swing - 18, speed);
        int bottom = layer.rows - 1;
        for (x = 0; x < period; x++) {
            for (int y = Math.max(0, bottom - high[x] - 12); y < layer.rows; y++) layer.set(x, y, body);
        }
        // The side of each summit away from the moon is in shadow
        for (int p = 0; p < peakCount; p++) {
            int summit = peaks[p] % period;
            int top = bottom - high[summit] - 12;
            for (int dy = 0; dy < 40; dy++)
                for (int dx = -(dy / 7); dx >= -(dy / 2) - 2; dx--) {
                    int column = (summit + dx + period) % period;
                    if (layer.get(column, top + dy) == body) layer.set(column, top + dy, shade);
                }
        }
        if (snow != 0) {
            for (int p = 0; p < peakCount; p++) {
                int tip = high[peaks[p] % period];
                if (tip < base + swing / 3) continue;
                for (int dx = -11; dx <= 11; dx++) {
                    int column = (peaks[p] + dx + period) % period;
                    int top = bottom - high[column] - 12;
                    // Snow reaches a ragged line below the summit
                    int line = bottom - tip - 12 + 8 + ((column * 7) % 5 < 2 ? 2 : 0) - Math.abs(dx) / 5;
                    for (int y = Math.max(0, top); y <= line; y++)
                        layer.set(column, y, dx < -1 ? 0xFF9D8AC8 : snow);
                }
            }
        }
        return layer;
    }

    private Layer forest(Random random, int period) {
        Layer layer = new Layer(period, 70, mGround - 60, 5);
        int[] hill = new int[period];
        for (int x = 0; x < period; x++) {
            double a = 2 * Math.PI * x / period;
            hill[x] = layer.rows - 22 - (int) Math.round(6 * Math.sin(a * 3) + 3 * Math.sin(a * 7 + 1));
        }

        // A far castle on the hill, with lit windows
        int castle = Math.min(period - 30, Math.max(60, mWidth * 2 / 3));
        castle(layer, castle, hill[castle]);

        for (int x = 0; x < period; x += 4 + random.nextInt(5)) {
            if (Math.abs(x - castle) < 20) continue;
            int tall = 10 + random.nextInt(13);
            int foot = hill[x] + 3;
            for (int row = 0; row < tall; row++) {
                // Tiers of branches, wider towards the foot
                int half = (row % 5) / 2 + row / 5;
                for (int dx = -half; dx <= half; dx++)
                    layer.set((x + dx + period) % period, foot - tall + row,
                        dx > 0 && dx == half ? 0xFF2E3D6E : 0xFF1B2248);
            }
        }
        for (int x = 0; x < period; x++)
            for (int y = hill[x]; y < layer.rows; y++) layer.set(x, y, 0xFF1B2248);
        return layer;
    }

    private static void castle(Layer layer, int middle, int foot) {
        int stone = 0xFF241F4A, edge = 0xFF3A3370, roof = 0xFF6A3F7E, window = 0xFFFFD77A;
        layer.fill(middle - 12, foot - 14, 24, 20, stone);
        for (int x = middle - 12; x < middle + 12; x += 4) layer.fill(x, foot - 16, 2, 2, stone);
        // Left tower, keep and right tower: left edge, width, height
        int[][] towers = {{middle - 17, 7, 24}, {middle - 5, 10, 32}, {middle + 11, 7, 21}};
        for (int[] tower : towers) {
            int left = tower[0], wide = tower[1], top = foot - tower[2];
            layer.fill(left, top, wide, tower[2] + 6, stone);
            layer.fill(left + wide - 1, top, 1, tower[2], edge);
            for (int row = 0; row < wide / 2 + 3; row++) {
                int half = row * (wide / 2 + 2) / (wide / 2 + 3);
                layer.fill(left + wide / 2 - half, top - wide / 2 - 3 + row, half * 2 + 1, 1, roof);
            }
            layer.fill(left + wide / 2, top - wide / 2 - 7, 1, 4, edge);
            layer.fill(left + wide / 2 + 1, top - wide / 2 - 7, 4, 2, 0xFFE0566B);
        }
        layer.fill(middle - 14, foot - 17, 1, 2, window);
        layer.fill(middle - 2, foot - 25, 1, 2, window);
        layer.fill(middle + 1, foot - 25, 1, 2, window);
        layer.fill(middle + 14, foot - 14, 1, 2, window);
        layer.fill(middle - 7, foot - 9, 1, 2, window);
        layer.fill(middle + 6, foot - 9, 1, 2, window);
        layer.fill(middle - 1, foot - 5, 3, 5, 0xFF8A5A3A);
    }

    private Layer path(Random random, int period) {
        int above = 24;
        Layer layer = new Layer(period, Math.max(above + 8, mHeight - mGround + above), mGround - above, 12);
        for (int x = 0; x < period; x++) {
            layer.set(x, above, 0xFF6BD39A);
            layer.set(x, above + 1, 0xFF46A57A);
            layer.set(x, above + 2, x % 7 < 4 ? 0xFF46A57A : 0xFF2F7262);
            layer.set(x, above + 3, x % 5 < 2 ? 0xFF2F7262 : 0xFF4A3558);
            for (int y = above + 4; y < layer.rows; y++) {
                int color = y < above + 14 ? 0xFF3F2D50 : 0xFF2A1F3E;
                int speck = random.nextInt(24);
                if (speck == 0) color = 0xFF5A4270;
                if (speck == 1) color = 0xFF241A36;
                layer.set(x, y, color);
            }
            if (random.nextInt(4) == 0) layer.set(x, above - 1, 0xFF6BD39A);
        }

        // Things along the path, never the same one twice in a row
        int previous = -1;
        for (int x = 14; x < period - 14; x += 22 + random.nextInt(20)) {
            int kind = random.nextInt(6);
            if (kind == previous) kind = (kind + 1) % 6;
            previous = kind;
            switch (kind) {
                case 0: // flowers
                    int[] petals = {0xFFFF8FB3, 0xFFFFE27A, 0xFF8FE6FF, 0xFFF4F1FF};
                    for (int i = 0; i < 4; i++) {
                        int fx = x + i * 3 + random.nextInt(2), high = 2 + random.nextInt(3);
                        layer.fill(fx, above - high, 1, high, 0xFF3F9A6E);
                        layer.fill(fx, above - high - 1, 1, 1, petals[random.nextInt(petals.length)]);
                    }
                    break;
                case 1: // mushrooms
                    layer.fill(x + 1, above - 3, 2, 3, 0xFFF1E0C4);
                    layer.fill(x - 1, above - 5, 6, 2, 0xFFE0566B);
                    layer.fill(x, above - 6, 4, 1, 0xFFE0566B);
                    layer.set(x + 1, above - 5, 0xFFFFF1F1);
                    layer.set(x + 3, above - 4, 0xFFFFF1F1);
                    layer.fill(x + 7, above - 2, 1, 2, 0xFFF1E0C4);
                    layer.fill(x + 6, above - 3, 3, 1, 0xFFE0566B);
                    break;
                case 2: // rocks
                    layer.fill(x, above - 3, 7, 3, 0xFF55598A);
                    layer.fill(x + 1, above - 4, 4, 1, 0xFF7479AA);
                    layer.fill(x + 1, above - 3, 3, 1, 0xFF7479AA);
                    layer.fill(x + 8, above - 2, 3, 2, 0xFF55598A);
                    break;
                case 3: // bush
                    layer.fill(x, above - 5, 11, 5, 0xFF2F7262);
                    layer.fill(x + 2, above - 7, 6, 2, 0xFF2F7262);
                    layer.fill(x + 3, above - 7, 3, 1, 0xFF46A57A);
                    layer.fill(x + 1, above - 5, 3, 1, 0xFF46A57A);
                    layer.set(x + 7, above - 3, 0xFFFF8FB3);
                    layer.set(x + 3, above - 2, 0xFFFF8FB3);
                    break;
                case 4: // signpost
                    layer.fill(x + 4, above - 11, 2, 11, 0xFF6E4A3A);
                    layer.fill(x, above - 14, 10, 6, 0xFF9A6B4C);
                    layer.fill(x + 10, above - 13, 1, 4, 0xFF9A6B4C);
                    layer.fill(x + 11, above - 12, 1, 2, 0xFF9A6B4C);
                    layer.fill(x + 2, above - 12, 6, 1, 0xFF4B3226);
                    layer.fill(x + 2, above - 10, 4, 1, 0xFF4B3226);
                    break;
                default: // lamp post
                    layer.fill(x + 2, above - 18, 2, 18, 0xFF231D3E);
                    layer.fill(x, above - 1, 6, 1, 0xFF231D3E);
                    layer.fill(x, above - 23, 6, 1, 0xFF231D3E);
                    layer.fill(x, above - 22, 6, 5, 0xFF231D3E);
                    layer.fill(x + 1, above - 22, 4, 4, 0xFFFFD77A);
                    layer.fill(x + 2, above - 21, 2, 2, 0xFFFFF6CF);
                    break;
            }
        }
        return layer;
    }

    // The adventurer and company

    private static final String[] BODY = {
        "......oooo......",
        "....oohhhhoo....",
        "...ohhhhhhhho...",
        "...ohhHHHHhhho..",
        "..ohhHsssssho...",
        "..ohHsssesseo...",
        "..ohHssssssso...",
        "...oHHssssso....",
        "....oCccccco....",
        "...occctttto....",
        "....oTtttttoo...",
        "....oTtttttssl..",
        "....oBBBByBo.l..",
        "....oTtttTto.l..",
    };
    /** Legs for the four steps of the walk: apart, passing, apart with the other leg, passing. */
    private static final String[][] LEGS = {
        {"...oTTttttTo....", "...oTTo..oTTo...", "...oTo....oTo...", "..obbo....obbo..", "..oooo....oooo.."},
        {"....otttTTo.....", "....oTToTTo.....", ".....oTTTo......", ".....oTTTo......", ".....obbbo......",
            ".....ooooo......"},
        {"...otTTtttTo....", "...oTTo..oTTo...", "....oTo..oTo....", "...obbo...obbo..", "...oooo...oooo.."},
        {"....oTTttto.....", "....oTToTTo.....", ".....oTTTTo.....", ".....oTTTTo.....", ".....obbbbo.....",
            ".....oooooo....."},
    };
    /** The scarf streaming behind. */
    private static final String[][] SCARF = {
        {"cc..", ".ccc", "..Cc"},
        {"....", "cccc", "CC.."},
    };
    private static final String[] LANTERN = {".lll.", "lyyyl", "lywyl", "lyyyl", ".lll."};

    private void hero(int[] out, int x, int y, int step) {
        art(out, SCARF[step % 2], x + 1, y + 8);
        art(out, BODY, x, y);
        art(out, LEGS[step], x, y + BODY.length);
        art(out, LANTERN, x + 11, y + 13 + (step == 2 ? 1 : 0));
    }

    private void art(int[] out, String[] rows, int x, int y) {
        for (int row = 0; row < rows.length; row++)
            for (int column = 0; column < rows[row].length(); column++) {
                int color = color(rows[row].charAt(column));
                if (color != 0) set(out, x + column, y + row, color);
            }
    }

    private static int color(char c) {
        switch (c) {
            case 'o': return 0xFF120F24; // outline
            case 'h': return 0xFF43B3AE; // hood
            case 'H': return 0xFF2B7A7E;
            case 's': return 0xFFF6C8A0; // skin
            case 'e': return 0xFF1A1533;
            case 'c': return 0xFFEC5F74; // scarf
            case 'C': return 0xFFA93D59;
            case 't': return 0xFF6675E6; // tunic
            case 'T': return 0xFF434EAA;
            case 'B': return 0xFF3A2A3C; // belt
            case 'b': return 0xFF8A5C44; // boots
            case 'l': return 0xFF9C7A34; // lantern
            case 'y': return 0xFFFFD36B;
            case 'w': return 0xFFFFF8D8;
            default: return 0;
        }
    }

    private void lanternGlow(int[] out, int x, int y, long frame) {
        int flicker = (int) (frame % 7 < 3 ? 0 : 1);
        int outer = 19 + flicker;
        for (int dy = -outer; dy <= outer; dy++)
            for (int dx = -outer; dx <= outer; dx++) {
                int square = dx * dx + dy * dy;
                if (square > outer * outer) continue;
                // Rings of light, each a clear step
                float strength = square <= 64 ? .30f : square <= 169 ? .18f : .08f;
                blend(out, x + dx, y + dy, 0xFFFFB45A, strength);
            }
    }

    private static final String[] WISP = {"..www..", ".wWWWw.", "wWeWeWw", "wWWWWWw", ".wWWWw.", "..w.w.."};

    private void wisp(int[] out, int x, int y, long frame) {
        int bob = (int) Math.round(3 * Math.sin(frame / 4.0));
        int drift = (int) Math.round(2 * Math.sin(frame / 11.0));
        x += drift;
        y += bob;
        for (int dy = -8; dy <= 8; dy++)
            for (int dx = -8; dx <= 8; dx++)
                if (dx * dx + dy * dy <= 60) blend(out, x + 3 + dx, y + 3 + dy, 0xFF7FE6FF, .12f);
        for (int row = 0; row < WISP.length; row++)
            for (int column = 0; column < WISP[row].length(); column++) {
                char c = WISP[row].charAt(column);
                if (c == 'w') set(out, x + column, y + row, 0xFF7FD8F2);
                else if (c == 'W') set(out, x + column, y + row, 0xFFE4FCFF);
                else if (c == 'e') set(out, x + column, y + row, 0xFF1A1533);
            }
    }

    private void fireflies(int[] out, long frame) {
        int count = 6 + mWidth / 20;
        for (int i = 0; i < count; i++) {
            // Carried backwards slowly as the adventurer walks on
            long base = i * 97L + 13 - frame / 3;
            int x = (int) Math.floorMod(base, (long) (mWidth + 12)) - 6
                + (int) Math.round(4 * Math.sin(frame / 13.0 + i));
            int y = mGround - 12 - (i * 29 % 46) + (int) Math.round(3 * Math.sin(frame / 7.0 + i * 2));
            if ((frame / 3 + i * 5) % 11 < 3) continue;
            blend(out, x - 1, y, 0xFFFFE27A, .3f);
            blend(out, x + 1, y, 0xFFFFE27A, .3f);
            blend(out, x, y - 1, 0xFFFFE27A, .3f);
            blend(out, x, y + 1, 0xFFFFE27A, .3f);
            set(out, x, y, 0xFFFFF1A8);
        }
    }

    // Pixels

    private void set(int[] out, int x, int y, int color) {
        if (x >= 0 && x < mWidth && y >= 0 && y < mHeight) out[y * mWidth + x] = color;
    }

    private void blend(int[] out, int x, int y, int color, float amount) {
        if (x >= 0 && x < mWidth && y >= 0 && y < mHeight)
            out[y * mWidth + x] = mix(out[y * mWidth + x], color, amount);
    }

    private static int mix(int under, int over, float amount) {
        int r = (int) (((under >> 16) & 255) * (1 - amount) + ((over >> 16) & 255) * amount);
        int g = (int) (((under >> 8) & 255) * (1 - amount) + ((over >> 8) & 255) * amount);
        int b = (int) ((under & 255) * (1 - amount) + (over & 255) * amount);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** A picture with clear (0) pixels. */
    private static final class Sprite {

        final int width, height;
        private final int[] mPixels;

        Sprite(int width, int height) {
            this.width = width;
            this.height = height;
            mPixels = new int[width * height];
        }

        int get(int x, int y) {
            return mPixels[y * width + x];
        }

        void set(int x, int y, int color) {
            if (x >= 0 && x < width && y >= 0 && y < height) mPixels[y * width + x] = color;
        }

        void draw(PixelWorld world, int[] out, int left, int top) {
            for (int y = 0; y < height; y++)
                for (int x = 0; x < width; x++)
                    if (mPixels[y * width + x] != 0) world.set(out, left + x, top + y, mPixels[y * width + x]);
        }

    }

    /** A strip of scenery that repeats sideways and scrolls past. */
    private static final class Layer {

        final int period, rows;
        private final int mTop, mSpeed;
        private final int[] mPixels;

        /**
         * @param speed art pixels moved each second
         */
        Layer(int period, int rows, int top, int speed) {
            this.period = period;
            this.rows = rows;
            mTop = top;
            mSpeed = speed;
            mPixels = new int[period * rows];
        }

        void set(int x, int y, int color) {
            if (x >= 0 && x < period && y >= 0 && y < rows) mPixels[y * period + x] = color;
        }

        int get(int x, int y) {
            return x >= 0 && x < period && y >= 0 && y < rows ? mPixels[y * period + x] : 0;
        }

        void fill(int x, int y, int width, int height, int color) {
            for (int dy = 0; dy < height; dy++)
                for (int dx = 0; dx < width; dx++) set(x + dx, y + dy, color);
        }

        void draw(PixelWorld world, int[] out, long frame) {
            int offset = (int) (frame * mSpeed / FRAMES_PER_SECOND % period);
            int width = world.mWidth;
            for (int y = 0; y < rows; y++) {
                int row = mTop + y;
                if (row < 0 || row >= world.mHeight) continue;
                int from = y * period, to = row * width;
                for (int x = 0, source = offset; x < width; x++, source++) {
                    if (source == period) source = 0;
                    int color = mPixels[from + source];
                    if (color != 0) out[to + x] = color;
                }
            }
        }

    }

}
