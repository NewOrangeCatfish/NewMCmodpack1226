package io.github.neworangecatfish.btcf.guide.client;

import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.core.guide.GuideBook;
import io.github.neworangecatfish.btcf.core.guide.GuidePaginator;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Our own guide book screen: the vanilla book picture, the contents and the pages of one {@link GuideBook}. Needs no other
 * mod (Tinkers' Mantle books are separate). Text is wrapped and cut into pages here, because the font width is only known on
 * the client; the cutting rules are in {@link GuidePaginator}.
 */
public final class GuideScreen extends Screen {
    private static final ResourceLocation BOOK = new ResourceLocation("textures/gui/book.png");
    private static final int PAGE_W = 192;
    private static final int TEXT_W = 114;
    private static final int TEXT_X = 36;
    private static final int TEXT_Y = 32;
    private static final int LINE_H = 9;
    private static final int LINES = 14;
    /** Contents rows: a title on one line, or on two. */
    private static final int ENTRY_H = 12;
    private static final int ENTRY_TALL_H = 17;
    private static final int CONTENTS_TOP = TEXT_Y + 14;
    /** No contents row reaches below this: the page arrow starts here and the page picture ends just under it. */
    private static final int CONTENTS_BOTTOM = 164;

    private final String bookId;
    private GuideBook book;
    /** The first chapter listed on each contents page. */
    private final List<Integer> contentsFirst = new ArrayList<>();
    /** Pages after the contents: the wrapped lines and the chapter they belong to. */
    private final List<List<String>> pages = new ArrayList<>();
    private final List<Integer> pageChapter = new ArrayList<>();
    private final List<Integer> chapterFirstPage = new ArrayList<>();
    private int page; // first the contents pages, then the text pages
    private PageButton back;
    private PageButton forward;

    public GuideScreen(String bookId) {
        super(Component.translatable("item.btcf.starter_guide"));
        this.bookId = bookId;
    }

    /** The loaded book of an id, or a one chapter error book when the file is missing. */
    public static GuideBook load(String id) {
        ResourceLocation loc = new ResourceLocation("btcf", "guide/" + id + ".json");
        try (var reader = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(loc), StandardCharsets.UTF_8)) {
            return GuideBook.parse(id, JsonParser.parseReader(reader).getAsJsonObject());
        } catch (IOException | RuntimeException e) {
            return new GuideBook(id, "Guide", List.of(new GuideBook.Chapter("missing", "Missing book", "", List.of("Could not read " + loc + "."))));
        }
    }

    @Override
    protected void init() {
        if (book == null) {
            book = load(bookId);
            paginate();
        }
        int left = (width - PAGE_W) / 2;
        addRenderableWidget(Button.builder(Component.translatable("btcf.guide.contents"), b -> goTo(0)).bounds(width / 2 - 100, 196, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 + 2, 196, 98, 20).build());
        back = addRenderableWidget(new PageButton(left + 43, 159, false, b -> goTo(page - 1), true));
        forward = addRenderableWidget(new PageButton(left + 116, 159, true, b -> goTo(page + 1), true));
        updateButtons();
    }

    private void paginate() {
        pages.clear();
        pageChapter.clear();
        chapterFirstPage.clear();
        contentsFirst.clear();
        contentsFirst.add(0);
        int bottom = CONTENTS_TOP;
        for (int c = 0; c < book.chapters().size(); c++) {
            if (bottom + entryHeight(c) > CONTENTS_BOTTOM && c > contentsFirst.get(contentsFirst.size() - 1)) {
                contentsFirst.add(c);
                bottom = CONTENTS_TOP;
            }
            bottom += entryHeight(c);
        }
        var splitter = font.getSplitter();
        for (int c = 0; c < book.chapters().size(); c++) {
            GuideBook.Chapter ch = book.chapters().get(c);
            List<String> lines = new ArrayList<>();
            wrap(lines, splitter.splitLines(FormattedText.of(ch.title()), TEXT_W, Style.EMPTY.withBold(true)), "## ", "## ");
            lines.add("");
            for (String para : ch.text()) {
                if (para.startsWith("# ")) {
                    if (!lines.isEmpty() && !lines.get(lines.size() - 1).isEmpty()) {
                        lines.add("");
                    }
                    wrap(lines, splitter.splitLines(FormattedText.of(para.substring(2)), TEXT_W, Style.EMPTY.withBold(true)), "# ", "# ");
                } else if (para.startsWith("- ")) {
                    wrap(lines, splitter.splitLines(FormattedText.of(para.substring(2)), TEXT_W - 8, Style.EMPTY), "\u2022 ", "  ");
                } else {
                    wrap(lines, splitter.splitLines(FormattedText.of(para), TEXT_W, Style.EMPTY), "", "");
                    lines.add("");
                }
            }
            chapterFirstPage.add(contentsFirst.size() + pages.size());
            for (List<String> p : GuidePaginator.paginate(lines, LINES)) {
                pages.add(p);
                pageChapter.add(c);
            }
        }
    }

    private static void wrap(List<String> out, List<FormattedText> wrapped, String first, String rest) {
        for (int i = 0; i < wrapped.size(); i++) {
            out.add((i == 0 ? first : rest) + wrapped.get(i).getString());
        }
    }

    private void goTo(int target) {
        int clamped = Math.max(0, Math.min(lastPage(), target));
        if (clamped != page) {
            page = clamped;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
        updateButtons();
    }

    private int lastPage() {
        return contentsFirst.size() + pages.size() - 1;
    }

    /** One past the last chapter listed on a contents page. */
    private int contentsEnd(int contentsPage) {
        return contentsPage + 1 < contentsFirst.size() ? contentsFirst.get(contentsPage + 1) : book.chapters().size();
    }

    private void updateButtons() {
        if (back != null) {
            back.visible = page > 0;
            forward.visible = page < lastPage();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (super.keyPressed(key, scan, mods)) {
            return true;
        }
        if (key == 262 || key == 266) { // right, page down
            goTo(page + 1);
            return true;
        }
        if (key == 263 || key == 265) { // left, page up
            goTo(page - 1);
            return true;
        }
        return false;
    }

    private List<FormattedCharSequence> entryTitle(int i) {
        return font.split(Component.literal(book.chapters().get(i).title()), TEXT_W - 16);
    }

    private int entryHeight(int i) {
        return entryTitle(i).size() > 1 ? ENTRY_TALL_H : ENTRY_H;
    }

    private int entryTop(int contentsPage, int i) {
        int top = CONTENTS_TOP;
        for (int before = contentsFirst.get(contentsPage); before < i; before++) {
            top += entryHeight(before);
        }
        return top;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // the buttons first: the page arrow sits on top of the lowest contents rows
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (page < contentsFirst.size() && button == 0) {
            int left = (width - PAGE_W) / 2;
            for (int i = contentsFirst.get(page); i < contentsEnd(page); i++) {
                int top = entryTop(page, i);
                if (mx >= left + TEXT_X && mx < left + TEXT_X + TEXT_W && my >= top && my < top + entryHeight(i)) {
                    goTo(chapterFirstPage.get(i));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int left = (width - PAGE_W) / 2;
        g.blit(BOOK, left, 2, 0, 0, PAGE_W, PAGE_W);
        int x = left + TEXT_X;
        if (page < contentsFirst.size()) {
            g.drawString(font, Component.literal(book.title()).withStyle(ChatFormatting.BOLD), x, TEXT_Y, 0x7A1F1F, false);
            for (int i = contentsFirst.get(page); i < contentsEnd(page); i++) {
                GuideBook.Chapter ch = book.chapters().get(i);
                int top = entryTop(page, i);
                int height = entryHeight(i);
                boolean hover = mx >= x && mx < x + TEXT_W && my >= top && my < top + height;
                if (hover) {
                    g.fill(x - 1, top - 1, x + TEXT_W, top + height - 1, 0x33000000);
                }
                Item item = ch.icon().isEmpty() ? Items.AIR : ForgeRegistries.ITEMS.getValue(new ResourceLocation(ch.icon()));
                if (item != null && item != Items.AIR) {
                    g.pose().pushPose();
                    g.pose().translate(x, top + (height - ENTRY_H) / 2, 0);
                    g.pose().scale(0.7F, 0.7F, 1F);
                    g.renderItem(new ItemStack(item), 0, 0);
                    g.pose().popPose();
                }
                var lines = entryTitle(i);
                int ty = top + (lines.size() > 1 ? 0 : 2);
                for (int l = 0; l < Math.min(2, lines.size()); l++) {
                    g.drawString(font, lines.get(l), x + 14, ty + l * 8, hover ? 0x7A1F1F : 0x000000, false);
                }
            }
        } else {
            int textPage = page - contentsFirst.size();
            List<String> lines = pages.get(textPage);
            for (int i = 0; i < lines.size(); i++) {
                String s = lines.get(i);
                int y = TEXT_Y + i * LINE_H;
                if (s.startsWith("## ")) {
                    g.drawString(font, Component.literal(s.substring(3)).withStyle(ChatFormatting.BOLD), x, y, 0x7A1F1F, false);
                } else if (s.startsWith("# ")) {
                    g.drawString(font, Component.literal(s.substring(2)).withStyle(ChatFormatting.BOLD), x, y, 0x4A3320, false);
                } else {
                    g.drawString(font, s, x, y, 0x000000, false);
                }
            }
            String indicator = (textPage + 1) + " / " + pages.size();
            g.drawString(font, indicator, left - font.width(indicator) + PAGE_W - 44, 18, 0x000000, false);
        }
        super.render(g, mx, my, partial);
    }
}
