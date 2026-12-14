package com.shopora.catalog.product;

import com.shopora.catalog.repository.ProductRepository;
import com.shopora.catalog.repository.SellerRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ProductDataLoader implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(ProductDataLoader.class);

  private final ProductRepository productRepository;
  private final SellerRepository sellerRepository;

  public ProductDataLoader(ProductRepository productRepository, SellerRepository sellerRepository) {
    this.productRepository = productRepository;
    this.sellerRepository = sellerRepository;
  }

  @Override
  public void run(String... args) {
    if (productRepository.count() > 0) {
      log.info("ProductDataLoader: products already seeded, skipping");
      return;
    }

    log.info("ProductDataLoader: seeding products");
    List<Seller> sellers = seedSellers();
    sellerRepository.saveAll(sellers);
    log.info("ProductDataLoader: sellers seeded count={}", sellers.size());

    List<Product> products = seedProducts(sellers);
    productRepository.saveAll(products);
    log.info("ProductDataLoader: products seeded count={}", products.size());
  }

  private List<Seller> seedSellers() {
    List<Seller> sellers = new ArrayList<>();

    sellers.add(
        new Seller(
            "SEL-101",
            "UrbanThread Official Store",
            "UrbanThread Retail Ventures Pvt. Ltd.",
            "27AABCU9603R1ZM",
            4.8,
            1840,
            "Mumbai, Maharashtra",
            "support@urbanthread.in",
            "+91-22-4890-1120",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-102",
            "CottonCraft Direct",
            "CottonCraft Apparels India Pvt. Ltd.",
            "29AAACC4120L1Z8",
            4.7,
            1290,
            "Bengaluru, Karnataka",
            "care@cottoncraft.in",
            "+91-80-4123-7890",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-103",
            "BlueForge Flagship",
            "BlueForge Lifestyle Pvt. Ltd.",
            "24AABCB7741D1Z5",
            4.8,
            960,
            "Ahmedabad, Gujarat",
            "help@blueforgedenim.in",
            "+91-79-4008-5512",
            true,
            "Ships in 1-2 business days"));

    sellers.add(
        new Seller(
            "SEL-104",
            "LinenLoom Studio",
            "LinenLoom Fashion House LLP",
            "07AAFFL5290K1Z2",
            4.6,
            745,
            "New Delhi, Delhi",
            "orders@linenloom.in",
            "+91-11-4567-3321",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-201",
            "StrideCraft Official Store",
            "StrideCraft Footwear India Ltd.",
            "09AABCS6318M1Z4",
            4.9,
            2310,
            "Agra, Uttar Pradesh",
            "support@stridecraft.in",
            "+91-562-401-8890",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-202",
            "AeroPace Sports Hub",
            "AeroPace Athletic Gear Pvt. Ltd.",
            "03AABCA8821P1Z9",
            4.8,
            1540,
            "Jalandhar, Punjab",
            "care@aeropace.in",
            "+91-181-462-9011",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-203",
            "HideWorks Tannery Store",
            "HideWorks Leather Exports Pvt. Ltd.",
            "33AABCH3902E1Z7",
            4.8,
            885,
            "Chennai, Tamil Nadu",
            "support@hideworks.in",
            "+91-44-4219-6630",
            true,
            "Ships in 1-2 business days"));

    sellers.add(
        new Seller(
            "SEL-301",
            "ChronoVault Luxury Boutique",
            "ChronoVault Timepieces Pvt. Ltd.",
            "29AABCC7194H1Z1",
            4.8,
            1120,
            "Bengaluru, Karnataka",
            "concierge@chronovault.in",
            "+91-80-4092-3100",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-302",
            "NomadPack Travel Store",
            "NomadPack Luggage & Gear Pvt. Ltd.",
            "27AABCN5482G1Z6",
            4.8,
            1675,
            "Pune, Maharashtra",
            "support@nomadpack.in",
            "+91-20-4855-7740",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-303",
            "SolisOptic Vision Studio",
            "SolisOptic Eyewear India Pvt. Ltd.",
            "06AABCS9044Q1Z3",
            4.7,
            930,
            "Gurugram, Haryana",
            "care@solisoptic.in",
            "+91-124-430-9910",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-304",
            "Aurelia Fine Accessories",
            "Aurelia Jewels & Lifestyle LLP",
            "08AAJFA6128B1Z0",
            4.7,
            680,
            "Jaipur, Rajasthan",
            "hello@aureliajewels.in",
            "+91-141-402-7765",
            true,
            "Ships in 1-2 business days"));

    sellers.add(
        new Seller(
            "SEL-401",
            "SonicPulse Official Store",
            "SonicPulse Consumer Electronics Pvt. Ltd.",
            "29AABCS4490N1Z2",
            4.9,
            3120,
            "Bengaluru, Karnataka",
            "support@sonicpulse.in",
            "+91-80-4711-2200",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-402",
            "KeyForge Tech Direct",
            "KeyForge Computing Systems Pvt. Ltd.",
            "36AABCK7185R1Z8",
            4.8,
            1490,
            "Hyderabad, Telangana",
            "help@keyforge.in",
            "+91-40-4850-6190",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-403",
            "OptiLens Pro Camera Hub",
            "OptiLens Digital Imaging Pvt. Ltd.",
            "27AABCO2819F1Z4",
            4.9,
            820,
            "Mumbai, Maharashtra",
            "prosupport@optilens.in",
            "+91-22-4920-8400",
            true,
            "Ships in 1-2 business days"));

    sellers.add(
        new Seller(
            "SEL-501",
            "LuminaNest Home Decor",
            "LuminaNest Interiors Pvt. Ltd.",
            "09AABCL8372T1Z5",
            4.7,
            910,
            "Noida, Uttar Pradesh",
            "care@luminanest.in",
            "+91-120-431-5590",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-502",
            "ClayCraft Studio Store",
            "ClayCraft Ceramics & Tableware LLP",
            "08AAJFC3419P1Z1",
            4.7,
            1180,
            "Jaipur, Rajasthan",
            "orders@claycraft.in",
            "+91-141-409-3380",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-503",
            "Hearth & Haven Official",
            "Hearth & Haven Home Textiles Pvt. Ltd.",
            "06AABCH6720J1Z3",
            4.6,
            790,
            "Panipat, Haryana",
            "support@hearthandhaven.in",
            "+91-180-401-2245",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-601",
            "ZenFlex Fitness Store",
            "ZenFlex Sports & Wellness Pvt. Ltd.",
            "29AABCZ5109K1Z6",
            4.8,
            1340,
            "Bengaluru, Karnataka",
            "care@zenflex.in",
            "+91-80-4155-9080",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-602",
            "IronCore Pro Equipment",
            "IronCore Fitness Equipment Pvt. Ltd.",
            "03AABCI9284L1Z1",
            4.8,
            1090,
            "Ludhiana, Punjab",
            "support@ironcorefit.in",
            "+91-161-468-7700",
            true,
            "Ships in 1-2 business days"));

    sellers.add(
        new Seller(
            "SEL-603",
            "HydroVault Official Store",
            "HydroVault Consumer Products Pvt. Ltd.",
            "24AABCH4910W1Z4",
            4.7,
            1620,
            "Surat, Gujarat",
            "help@hydrovault.in",
            "+91-261-405-3120",
            true,
            "Ships within 24 hours"));

    sellers.add(
        new Seller(
            "SEL-604",
            "VitalMetric Wellness Direct",
            "VitalMetric Healthcare Devices Pvt. Ltd.",
            "27AABCV7391R1Z9",
            4.6,
            850,
            "Mumbai, Maharashtra",
            "support@vitalmetric.in",
            "+91-22-4801-9940",
            true,
            "Ships within 24 hours"));

    return sellers;
  }

  private List<Product> seedProducts(List<Seller> sellers) {
    List<Product> products = new ArrayList<>();

    Seller s101 = findBySellerId(sellers, "SEL-101");
    Seller s102 = findBySellerId(sellers, "SEL-102");
    Seller s103 = findBySellerId(sellers, "SEL-103");
    Seller s104 = findBySellerId(sellers, "SEL-104");
    Seller s201 = findBySellerId(sellers, "SEL-201");
    Seller s202 = findBySellerId(sellers, "SEL-202");
    Seller s203 = findBySellerId(sellers, "SEL-203");
    Seller s301 = findBySellerId(sellers, "SEL-301");
    Seller s302 = findBySellerId(sellers, "SEL-302");
    Seller s303 = findBySellerId(sellers, "SEL-303");
    Seller s304 = findBySellerId(sellers, "SEL-304");
    Seller s401 = findBySellerId(sellers, "SEL-401");
    Seller s402 = findBySellerId(sellers, "SEL-402");
    Seller s403 = findBySellerId(sellers, "SEL-403");
    Seller s501 = findBySellerId(sellers, "SEL-501");
    Seller s502 = findBySellerId(sellers, "SEL-502");
    Seller s503 = findBySellerId(sellers, "SEL-503");
    Seller s601 = findBySellerId(sellers, "SEL-601");
    Seller s602 = findBySellerId(sellers, "SEL-602");
    Seller s603 = findBySellerId(sellers, "SEL-603");
    Seller s604 = findBySellerId(sellers, "SEL-604");

    // ==================== FASHION ====================
    products.add(
        product(
            1L,
            "FSH-001",
            "Premium Black Hoodie",
            "UrbanThread Apparel Pvt. Ltd.",
            "Premium quality oversized hoodie with a comfortable fit.",
            "Fashion",
            new BigDecimal("1499.00"),
            new BigDecimal("1999.00"),
            "photo-1556821840-3a63f95609a7",
            4.8,
            "30 Days Replacement Guarantee",
            "Premium oversized hoodie",
            8,
            s101,
            comments(
                "Rahul Sharma",
                5,
                "Excellent quality and very comfortable. The fabric feels premium.",
                LocalDate.of(2026, 11, 15),
                "Priya Patel",
                5,
                "Loved the oversized fit. Looks exactly like the pictures.",
                LocalDate.of(2026, 11, 12),
                "Amit Verma",
                4,
                "Good hoodie and nice material. Delivery was also quick.",
                LocalDate.of(2026, 11, 8))));

    products.add(
        product(
            2L,
            "FSH-002",
            "Minimal White T-Shirt",
            "CottonCraft Basics Co.",
            "Minimal everyday T-shirt made for effortless styling.",
            "Fashion",
            new BigDecimal("799.00"),
            new BigDecimal("1199.00"),
            "photo-1521572163474-6864f9cf17ab",
            4.6,
            "30 Days Replacement Guarantee",
            "Minimal everyday T-shirt",
            15,
            s102,
            comments(
                "Sneha Mehta",
                5,
                "Very soft fabric and perfect for daily wear.",
                LocalDate.of(2026, 11, 18),
                "Karan Singh",
                4,
                "Nice fit, although I would prefer slightly thicker fabric.",
                LocalDate.of(2026, 11, 10))));

    products.add(
        product(
            3L,
            "FSH-003",
            "Classic Denim Jacket",
            "BlueForge Denim Works",
            "Classic denim jacket with a timeless casual look.",
            "Fashion",
            new BigDecimal("2199.00"),
            new BigDecimal("2799.00"),
            "photo-1543076447-215ad9ba6923",
            4.7,
            "6 Months Stitching Warranty",
            "Classic denim jacket",
            12,
            s103,
            comments(
                "Vikram Joshi",
                5,
                "Great denim quality. Looks stylish and fits perfectly.",
                LocalDate.of(2026, 11, 16),
                "Neha Shah",
                4,
                "Really nice jacket for casual outings.",
                LocalDate.of(2026, 11, 9))));

    products.add(
        product(
            4L,
            "FSH-004",
            "Casual Beige Shirt",
            "LinenLoom Clothing Co.",
            "Comfortable casual shirt for everyday styling.",
            "Fashion",
            new BigDecimal("1199.00"),
            new BigDecimal("1599.00"),
            "photo-1598033129183-c4f50c736f10",
            4.5,
            "30 Days Replacement Guarantee",
            "Comfortable casual shirt",
            18,
            s104,
            comments(
                "Rohit Gupta",
                5,
                "Great colour and comfortable material.",
                LocalDate.of(2026, 11, 14),
                "Ananya Rao",
                4,
                "Good shirt for everyday use. Fits well.",
                LocalDate.of(2026, 11, 6))));

    products.add(
        product(
            5L,
            "FSH-005",
            "Oversized Graphic Tee",
            "StreetVibe Originals",
            "Trendy oversized graphic T-shirt with a relaxed fit.",
            "Fashion",
            new BigDecimal("999.00"),
            new BigDecimal("1399.00"),
            "photo-1503341504253-dff4815485f1",
            4.6,
            "30 Days Replacement Guarantee",
            "Oversized graphic tee",
            20,
            s101,
            comments(
                "Arjun Malhotra",
                5,
                "Amazing oversized fit. The print looks great.",
                LocalDate.of(2026, 11, 17),
                "Meera Nair",
                4,
                "Comfortable and stylish. Worth the price.",
                LocalDate.of(2026, 11, 11))));

    products.add(
        product(
            6L,
            "FSH-006",
            "Slim Fit Black Jeans",
            "BlueForge Denim Works",
            "Modern slim fit jeans suitable for casual occasions.",
            "Fashion",
            new BigDecimal("1799.00"),
            new BigDecimal("2299.00"),
            "photo-1542272604-787c3835535d",
            4.7,
            "6 Months Stitching Warranty",
            "Slim fit black jeans",
            14,
            s103,
            comments(
                "Aditya Kumar",
                5,
                "Perfect slim fit and comfortable denim.",
                LocalDate.of(2026, 11, 13),
                "Pooja Desai",
                4,
                "Good quality jeans. Sizing is accurate.",
                LocalDate.of(2026, 11, 7))));

    products.add(
        product(
            7L,
            "FSH-007",
            "Premium Cotton Sweatshirt",
            "CottonCraft Basics Co.",
            "Soft cotton sweatshirt with a relaxed silhouette.",
            "Fashion",
            new BigDecimal("1599.00"),
            new BigDecimal("1999.00"),
            "photo-1578681994506-b8f463449011",
            4.8,
            "30 Days Replacement Guarantee",
            "Soft cotton sweatshirt",
            11,
            s102,
            comments(
                "Sahil Kapoor",
                5,
                "Super soft and comfortable. Great for winter.",
                LocalDate.of(2026, 11, 19),
                "Isha Patel",
                5,
                "Excellent quality. I would definitely recommend it.",
                LocalDate.of(2026, 11, 10))));

    // ==================== FOOTWEAR ====================
    products.add(
        product(
            8L,
            "FTW-008",
            "Classic Sneakers",
            "StrideCraft Footwear Ltd.",
            "Stylish sneakers designed for everyday comfort.",
            "Footwear",
            new BigDecimal("2499.00"),
            new BigDecimal("2999.00"),
            "photo-1542291026-7eec264c27ff",
            4.9,
            "6 Months Sole & Stitching Warranty",
            "Stylish sneakers",
            8,
            s201,
            comments(
                "Dev Patel",
                5,
                "Very comfortable sneakers. Great design and finish.",
                LocalDate.of(2026, 11, 18),
                "Nikhil Jain",
                5,
                "Excellent quality. Comfortable even after long walks.",
                LocalDate.of(2026, 11, 12))));

    products.add(
        product(
            9L,
            "FTW-009",
            "Sport Running Shoes",
            "AeroPace Athletics",
            "Lightweight running shoes for active everyday use.",
            "Footwear",
            new BigDecimal("2799.00"),
            new BigDecimal("3499.00"),
            "photo-1460353581641-37baddab0fa2",
            4.8,
            "6 Months Manufacturer Warranty",
            "Lightweight running shoes",
            16,
            s202,
            comments(
                "Manish Yadav",
                5,
                "Lightweight and supportive. Great for running.",
                LocalDate.of(2026, 11, 16),
                "Riya Soni",
                4,
                "Good shoes with nice cushioning.",
                LocalDate.of(2026, 11, 9))));

    products.add(
        product(
            10L,
            "FTW-010",
            "White Casual Sneakers",
            "StrideCraft Footwear Ltd.",
            "Clean white sneakers that pair with almost any outfit.",
            "Footwear",
            new BigDecimal("2299.00"),
            new BigDecimal("2899.00"),
            "photo-1495555961986-6d4c1ecb7be3",
            4.7,
            "6 Months Sole & Stitching Warranty",
            "White casual sneakers",
            13,
            s201,
            comments(
                "Aarav Shah",
                5,
                "Clean design and comfortable fit. Goes with everything.",
                LocalDate.of(2026, 11, 14),
                "Tanya Roy",
                4,
                "Looks beautiful. Easy to style with casual outfits.",
                LocalDate.of(2026, 11, 5))));

    products.add(
        product(
            11L,
            "FTW-011",
            "Premium Leather Boots",
            "HideWorks Craftsmanship",
            "Durable leather boots with a refined design.",
            "Footwear",
            new BigDecimal("3999.00"),
            new BigDecimal("4999.00"),
            "photo-1520639888713-7851133b1ed0",
            4.8,
            "1 Year Genuine Leather Warranty",
            "Durable leather boots",
            7,
            s203,
            comments(
                "Kunal Arora",
                5,
                "Premium finish and excellent build quality.",
                LocalDate.of(2026, 11, 15),
                "Simran Kaur",
                4,
                "Stylish boots. Took a little time to break in.",
                LocalDate.of(2026, 11, 8))));

    products.add(
        product(
            12L,
            "FTW-012",
            "Everyday Sports Shoes",
            "AeroPace Athletics",
            "Comfortable sports shoes for daily activities.",
            "Footwear",
            new BigDecimal("1999.00"),
            new BigDecimal("2599.00"),
            "photo-1539185441755-769473a23570",
            4.5,
            "6 Months Manufacturer Warranty",
            "Comfortable sports shoes",
            19,
            s202,
            comments(
                "Pranav Shah",
                5,
                "Good everyday shoes at a reasonable price.",
                LocalDate.of(2026, 11, 13),
                "Divya Menon",
                4,
                "Comfortable and lightweight.",
                LocalDate.of(2026, 11, 4))));

    products.add(
        product(
            13L,
            "FTW-013",
            "Classic Casual Loafers",
            "HideWorks Craftsmanship",
            "Versatile loafers with a sophisticated casual look.",
            "Footwear",
            new BigDecimal("1899.00"),
            new BigDecimal("2499.00"),
            "photo-1533867617858-e7b97e060509",
            4.6,
            "6 Months Sole & Stitching Warranty",
            "Versatile loafers",
            10,
            s203,
            comments(
                "Akash Mehta",
                5,
                "Smart design and comfortable for office wear.",
                LocalDate.of(2026, 11, 17),
                "Kavya Iyer",
                4,
                "Nice loafers with a premium appearance.",
                LocalDate.of(2026, 11, 6))));

    // ==================== ACCESSORIES ====================
    products.add(
        product(
            14L,
            "ACC-014",
            "Luxury Wrist Watch",
            "ChronoVault Horology",
            "A timeless wristwatch with a premium modern design.",
            "Accessories",
            new BigDecimal("3499.00"),
            new BigDecimal("4299.00"),
            "photo-1523275335684-37898b6baf30",
            4.7,
            "2 Years Movement Warranty",
            "Timeless wristwatch",
            8,
            s301,
            comments(
                "Rahul Khanna",
                5,
                "Beautiful watch. The finish looks much more expensive.",
                LocalDate.of(2026, 11, 18),
                "Nisha Shah",
                4,
                "Elegant design and comfortable strap.",
                LocalDate.of(2026, 11, 7))));

    products.add(
        product(
            15L,
            "ACC-015",
            "Modern Backpack",
            "NomadPack Gear Co.",
            "A versatile backpack for work, travel and everyday use.",
            "Accessories",
            new BigDecimal("1899.00"),
            new BigDecimal("2399.00"),
            "photo-1553062407-98eeb64c6a62",
            4.8,
            "1 Year Zipper & Seam Warranty",
            "Versatile backpack",
            8,
            s302,
            comments(
                "Saurabh Mishra",
                5,
                "Spacious and practical. Great for office and travel.",
                LocalDate.of(2026, 11, 16),
                "Aditi Rao",
                5,
                "Good material and plenty of storage space.",
                LocalDate.of(2026, 11, 10))));

    products.add(
        product(
            16L,
            "ACC-016",
            "Premium Sunglasses",
            "SolisOptic Eyewear",
            "Modern sunglasses with a clean premium look.",
            "Accessories",
            new BigDecimal("1299.00"),
            new BigDecimal("1799.00"),
            "photo-1511499767150-a48a237f0083",
            4.7,
            "1 Year UV Lens & Frame Warranty",
            "Modern sunglasses",
            17,
            s303,
            comments(
                "Ishita Kapoor",
                5,
                "Stylish sunglasses with a comfortable fit.",
                LocalDate.of(2026, 11, 14),
                "Rakesh Patel",
                4,
                "Good design and value for money.",
                LocalDate.of(2026, 11, 5))));

    products.add(
        product(
            17L,
            "ACC-017",
            "Minimal Leather Wallet",
            "HideWorks Craftsmanship",
            "Compact wallet with a minimalist leather finish.",
            "Accessories",
            new BigDecimal("899.00"),
            new BigDecimal("1299.00"),
            "photo-1627123424574-724758594e93",
            4.6,
            "1 Year Leather Craft Warranty",
            "Compact minimalist wallet",
            22,
            s203,
            comments(
                "Harsh Vora",
                5,
                "Compact and useful. Fits easily into my pocket.",
                LocalDate.of(2026, 11, 15),
                "Neel Shah",
                4,
                "Nice minimalist wallet with a good finish.",
                LocalDate.of(2026, 11, 8))));

    products.add(
        product(
            20L,
            "ACC-020",
            "Premium Silver Bracelet",
            "Aurelia Sterling Jewels",
            "Elegant bracelet designed to complement your style.",
            "Accessories",
            new BigDecimal("1199.00"),
            new BigDecimal("1599.00"),
            "photo-1611591437281-460bfbe1220a",
            4.7,
            "6 Months Anti-Tarnish Warranty",
            "Elegant silver bracelet",
            14,
            s304,
            comments(
                "Sanjay Rao",
                5,
                "Looks elegant and has a nice polished finish.",
                LocalDate.of(2026, 11, 12),
                "Mansi Patel",
                4,
                "Beautiful accessory for everyday styling.",
                LocalDate.of(2026, 11, 3))));

    // ==================== ELECTRONICS ====================
    products.add(
        product(
            21L,
            "ELC-021",
            "Wireless Headphones",
            "SonicPulse Acoustics Pvt. Ltd.",
            "Enjoy your music with comfortable wireless headphones.",
            "Electronics",
            new BigDecimal("2999.00"),
            new BigDecimal("3999.00"),
            "photo-1505740420928-5e560c06d30e",
            4.9,
            "1 Year Brand Warranty",
            "Comfortable wireless headphones",
            12,
            s401,
            comments(
                "Rohan Kulkarni",
                5,
                "Excellent sound quality and comfortable ear cushions.",
                LocalDate.of(2026, 11, 18),
                "Anjali Singh",
                5,
                "Great battery life and impressive audio quality.",
                LocalDate.of(2026, 11, 11))));

    products.add(
        product(
            23L,
            "ELC-023",
            "Portable Bluetooth Speaker",
            "SonicPulse Acoustics Pvt. Ltd.",
            "Compact speaker with rich sound for indoor and outdoor use.",
            "Electronics",
            new BigDecimal("1999.00"),
            new BigDecimal("2699.00"),
            "photo-1608043152269-423dbba4e7e1",
            4.7,
            "1 Year Brand Warranty",
            "Compact Bluetooth speaker",
            18,
            s401,
            comments(
                "Varun Bhat",
                5,
                "Surprisingly powerful sound for its size.",
                LocalDate.of(2026, 11, 13),
                "Diya Shah",
                4,
                "Portable and easy to use. Good sound quality.",
                LocalDate.of(2026, 11, 6))));

    products.add(
        product(
            24L,
            "ELC-024",
            "Wireless Gaming Mouse",
            "KeyForge Peripherals",
            "Responsive wireless mouse for gaming and productivity.",
            "Electronics",
            new BigDecimal("1499.00"),
            new BigDecimal("1999.00"),
            "photo-1527814050087-3793815479db",
            4.6,
            "1 Year Replacement Warranty",
            "Responsive wireless mouse",
            21,
            s402,
            comments(
                "Aman Verma",
                5,
                "Very responsive and comfortable for long gaming sessions.",
                LocalDate.of(2026, 11, 15),
                "Riya Kapoor",
                4,
                "Good mouse with a reliable wireless connection.",
                LocalDate.of(2026, 11, 7))));

    products.add(
        product(
            25L,
            "ELC-025",
            "Mechanical Keyboard",
            "KeyForge Peripherals",
            "Mechanical keyboard with tactile keys and a premium build.",
            "Electronics",
            new BigDecimal("3499.00"),
            new BigDecimal("4299.00"),
            "photo-1587829741301-dc798b83add3",
            4.8,
            "1 Year Manufacturer Warranty",
            "Premium mechanical keyboard",
            9,
            s402,
            comments(
                "Siddharth Rao",
                5,
                "Great typing experience and excellent build quality.",
                LocalDate.of(2026, 11, 18),
                "Tanvi Mehta",
                5,
                "Love the tactile feedback. Perfect for work.",
                LocalDate.of(2026, 11, 9))));

    products.add(
        product(
            26L,
            "ELC-026",
            "Premium Camera",
            "OptiLens Imaging Corp.",
            "Capture memorable moments with this versatile camera.",
            "Electronics",
            new BigDecimal("24999.00"),
            new BigDecimal("28999.00"),
            "photo-1516035069371-29a1b244cc32",
            4.9,
            "2 Years Official Manufacturer Warranty",
            "Versatile premium camera",
            5,
            s403,
            comments(
                "Nitin Joshi",
                5,
                "Excellent image quality and easy to operate.",
                LocalDate.of(2026, 11, 14),
                "Shruti Nair",
                5,
                "Great camera for travel and everyday photography.",
                LocalDate.of(2026, 11, 5))));

    products.add(
        product(
            27L,
            "ELC-027",
            "Wireless Earbuds",
            "SonicPulse Acoustics Pvt. Ltd.",
            "Compact wireless earbuds for music and calls.",
            "Electronics",
            new BigDecimal("1799.00"),
            new BigDecimal("2499.00"),
            "photo-1606220945770-b5b6c2c55bf1",
            4.6,
            "1 Year Brand Warranty",
            "Compact wireless earbuds",
            24,
            s401,
            comments(
                "Deepak Sharma",
                5,
                "Good sound and comfortable fit for daily use.",
                LocalDate.of(2026, 11, 16),
                "Sana Khan",
                4,
                "Nice earbuds with good connectivity.",
                LocalDate.of(2026, 11, 8))));

    // ==================== HOME & LIVING ====================
    products.add(
        product(
            28L,
            "HOM-028",
            "Modern Table Lamp",
            "LuminaNest Lighting",
            "Minimal table lamp for a warm and cozy atmosphere.",
            "Home & Living",
            new BigDecimal("1499.00"),
            new BigDecimal("1999.00"),
            "photo-1507473885765-e6ed057f782c",
            4.7,
            "1 Year Electrical & Fixture Warranty",
            "Minimal table lamp",
            11,
            s501,
            comments(
                "Aarohi Shah",
                5,
                "Creates a lovely warm atmosphere in my room.",
                LocalDate.of(2026, 11, 15),
                "Keshav Rao",
                4,
                "Minimal design and good lighting.",
                LocalDate.of(2026, 11, 7))));

    products.add(
        product(
            29L,
            "HOM-029",
            "Ceramic Coffee Mug",
            "ClayCraft Artisans",
            "Elegant ceramic mug for your everyday coffee ritual.",
            "Home & Living",
            new BigDecimal("499.00"),
            new BigDecimal("699.00"),
            "photo-1514228742587-6b1558fcca3d",
            4.5,
            "Transit Breakage Replacement Guarantee",
            "Elegant ceramic mug",
            30,
            s502,
            comments(
                "Mukul Jain",
                5,
                "Beautiful mug and comfortable to hold.",
                LocalDate.of(2026, 11, 12),
                "Shreya Patel",
                4,
                "Simple and elegant. Good quality ceramic.",
                LocalDate.of(2026, 11, 4))));

    products.add(
        product(
            30L,
            "HOM-030",
            "Minimal Wall Clock",
            "LuminaNest Lighting",
            "Contemporary wall clock for modern interiors.",
            "Home & Living",
            new BigDecimal("1199.00"),
            new BigDecimal("1599.00"),
            "photo-1563861826100-9cb868fdbe1c",
            4.6,
            "1 Year Quartz Movement Warranty",
            "Contemporary wall clock",
            13,
            s501,
            comments(
                "Amit Shah",
                5,
                "Looks great on the wall. Clean and modern design.",
                LocalDate.of(2026, 11, 14),
                "Radhika Nair",
                4,
                "Nice clock and easy to match with home decor.",
                LocalDate.of(2026, 11, 6))));

    products.add(
        product(
            31L,
            "HOM-031",
            "Decorative Plant Pot",
            "ClayCraft Artisans",
            "Stylish planter to bring a natural touch to your space.",
            "Home & Living",
            new BigDecimal("599.00"),
            new BigDecimal("899.00"),
            "photo-1485955900006-10f4d324d411",
            4.8,
            "Transit Breakage Replacement Guarantee",
            "Stylish planter",
            20,
            s502,
            comments(
                "Megha Joshi",
                5,
                "Looks beautiful with indoor plants. Great finish.",
                LocalDate.of(2026, 11, 18),
                "Rajat Singh",
                5,
                "Lovely planter and very good quality.",
                LocalDate.of(2026, 11, 10))));

    products.add(
        product(
            32L,
            "HOM-032",
            "Premium Cushion Set",
            "Hearth & Haven Furnishings",
            "Soft decorative cushions for a comfortable living space.",
            "Home & Living",
            new BigDecimal("999.00"),
            new BigDecimal("1399.00"),
            "photo-1584100936595-c0654b55a2e2",
            4.5,
            "30 Days Replacement Guarantee",
            "Soft decorative cushions",
            16,
            s503,
            comments(
                "Ira Kapoor",
                5,
                "Soft and comfortable. Adds a nice touch to my sofa.",
                LocalDate.of(2026, 11, 13),
                "Mohit Verma",
                4,
                "Good cushion set with nice colours.",
                LocalDate.of(2026, 11, 5))));

    products.add(
        product(
            33L,
            "HOM-033",
            "Modern Ceramic Vase",
            "ClayCraft Artisans",
            "Decorative ceramic vase with a clean contemporary finish.",
            "Home & Living",
            new BigDecimal("899.00"),
            new BigDecimal("1199.00"),
            "photo-1578500494198-246f612d3b3d",
            4.7,
            "Transit Breakage Replacement Guarantee",
            "Decorative ceramic vase",
            14,
            s502,
            comments(
                "Nandini Shah",
                5,
                "Beautiful vase. Looks elegant on my dining table.",
                LocalDate.of(2026, 11, 17),
                "Harshit Patel",
                4,
                "Good design and quality. Looks just like the photos.",
                LocalDate.of(2026, 11, 8))));

    // ==================== FITNESS ====================
    products.add(
        product(
            34L,
            "FIT-034",
            "Premium Yoga Mat",
            "ZenFlex Wellness Gear",
            "Comfortable non-slip yoga mat for daily workouts.",
            "Fitness",
            new BigDecimal("999.00"),
            new BigDecimal("1399.00"),
            "photo-1603988363607-e1e4a66962c5",
            4.7,
            "6 Months Tear & Grip Warranty",
            "Comfortable yoga mat",
            18,
            s601,
            comments(
                "Ananya Gupta",
                5,
                "Great grip and comfortable cushioning for yoga.",
                LocalDate.of(2026, 11, 16),
                "Vivek Rao",
                4,
                "Good quality mat for home workouts.",
                LocalDate.of(2026, 11, 7))));

    products.add(
        product(
            35L,
            "FIT-035",
            "Adjustable Dumbbells",
            "IronCore Strength Systems",
            "Versatile dumbbells for strength training at home.",
            "Fitness",
            new BigDecimal("3999.00"),
            new BigDecimal("4999.00"),
            "photo-1583454110551-21f2fa2afe61",
            4.8,
            "2 Years Structural & Lock Warranty",
            "Versatile dumbbells",
            7,
            s602,
            comments(
                "Rishabh Jain",
                5,
                "Very useful for home workouts. Easy to adjust.",
                LocalDate.of(2026, 11, 18),
                "Sakshi Mehta",
                5,
                "Good build quality and saves a lot of space.",
                LocalDate.of(2026, 11, 11))));

    products.add(
        product(
            36L,
            "FIT-036",
            "Stainless Steel Water Bottle",
            "HydroVault Drinkware",
            "Reusable insulated bottle for hydration throughout the day.",
            "Fitness",
            new BigDecimal("699.00"),
            new BigDecimal("999.00"),
            "photo-1602143407151-7111542de6e8",
            4.6,
            "1 Year Vacuum Insulation Warranty",
            "Insulated water bottle",
            26,
            s603,
            comments(
                "Aman Shah",
                5,
                "Keeps water cool and is easy to carry.",
                LocalDate.of(2026, 11, 14),
                "Tina Roy",
                4,
                "Good bottle with a nice finish.",
                LocalDate.of(2026, 11, 6))));

    products.add(
        product(
            37L,
            "FIT-037",
            "Resistance Bands Set",
            "ZenFlex Wellness Gear",
            "Multi-resistance workout bands for home fitness training.",
            "Fitness",
            new BigDecimal("499.00"),
            new BigDecimal("799.00"),
            "photo-1598289431512-b97b0917affc",
            4.5,
            "6 Months Replacement Warranty",
            "Resistance workout bands",
            32,
            s601,
            comments(
                "Ravi Kumar",
                5,
                "Useful set for stretching and resistance training.",
                LocalDate.of(2026, 11, 13),
                "Priti Shah",
                4,
                "Good value and easy to use at home.",
                LocalDate.of(2026, 11, 5))));

    products.add(
        product(
            39L,
            "FIT-039",
            "Sports Gym Bag",
            "NomadPack Gear Co.",
            "Spacious gym bag for carrying your workout essentials.",
            "Fitness",
            new BigDecimal("1299.00"),
            new BigDecimal("1799.00"),
            "photo-1622560480654-d96214fdc887",
            4.7,
            "1 Year Zipper & Seam Warranty",
            "Spacious gym bag",
            12,
            s302,
            comments(
                "Siddharth Mehta",
                5,
                "Spacious and easy to carry. Perfect for the gym.",
                LocalDate.of(2026, 11, 17),
                "Neha Verma",
                4,
                "Nice bag with enough room for essentials.",
                LocalDate.of(2026, 11, 9))));

    products.add(
        product(
            40L,
            "FIT-040",
            "Digital Fitness Scale",
            "VitalMetric Health Tech",
            "Minimal digital weighing scale for everyday use.",
            "Fitness",
            new BigDecimal("1199.00"),
            new BigDecimal("1599.00"),
            "photo-1576610616656-d3aa5d1f4534",
            4.5,
            "1 Year Sensor & Electronics Warranty",
            "Minimal digital scale",
            9,
            s604,
            comments(
                "Aakash Verma",
                5,
                "Simple to use and gives consistent readings.",
                LocalDate.of(2026, 11, 12),
                "Mitali Shah",
                4,
                "Works well and has a clean design.",
                LocalDate.of(2026, 11, 4))));

    return products;
  }

  private Product product(
      Long id,
      String sku,
      String name,
      String companyName,
      String description,
      String category,
      BigDecimal price,
      BigDecimal oldPrice,
      String image,
      Double rating,
      String warranty,
      String descriptionShort,
      int stockQuantity,
      Seller seller,
      java.util.List<Comment> comments) {
    Product p =
        new Product(
            name,
            sku,
            companyName,
            description,
            category,
            price,
            oldPrice,
            image,
            rating,
            warranty,
            descriptionShort,
            stockQuantity,
            seller,
            comments);
    return p;
  }

  private List<Comment> comments(Object... args) {
    List<Comment> list = new ArrayList<>();
    for (int i = 0; i + 3 < args.length; i += 4) {
      list.add(
          new Comment(
              (String) args[i],
              (Integer) args[i + 1],
              (String) args[i + 2],
              (LocalDate) args[i + 3]));
    }
    return list;
  }

  private Seller findBySellerId(List<Seller> sellers, String sellerId) {
    return sellers.stream()
        .filter(s -> sellerId.equals(s.getSellerId()))
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Seller not found: " + sellerId));
  }
}
