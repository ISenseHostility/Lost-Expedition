package isensehostility.lost_expedition.dig;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What a single patch of suspicious dirt can hold. */
public enum Find implements StringRepresentable {
    PAGE_1("page_1"),
    PAGE_2("page_2"),
    PAGE_3("page_3"),
    RELIC("relic"),
    SUPPLY("supply");

    public static final Codec<Find> CODEC = StringRepresentable.fromEnum(Find::values);
    private static final Find[] PAGES = {PAGE_1, PAGE_2, PAGE_3};

    private final String name;

    Find(String name) {
        this.name = name;
    }

    public static Find page(int page) {
        return PAGES[page];
    }

    /** 0, 1 or 2 for the pages, -1 for everything else. */
    public int page() {
        return this.ordinal() < PAGES.length ? this.ordinal() : -1;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
