require('dotenv').config();
const bcrypt = require('bcryptjs');
const { Pool } = require('pg');

async function seed() {
  const pool = new Pool({ connectionString: process.env.DATABASE_URL });
  const adminPassword = process.env.ADMIN_INITIAL_PASSWORD;
  if (!adminPassword) {
    throw new Error('Set ADMIN_INITIAL_PASSWORD in environment before seeding');
  }
  const hash = await bcrypt.hash(adminPassword, 12);
  await pool.query(
    `INSERT INTO users (full_name, phone_normalized, password_hash, password_salt, role, account_status)
     VALUES ('Payar', '+255763923783', $1, 'bcrypt', 'ADMIN', 'ACTIVE')
     ON CONFLICT (phone_normalized) DO NOTHING`,
    [hash]
  );

  const packages = [
    ['Plain', 'Classic crispy fried cassava with fresh kachumbari.', 'Fried cassava, Kachumbari', 'Standard single portion', 1000, 'pkg_plain', false, true],
    ['Double', 'Double serving of crunchy fried cassava and kachumbari.', 'Fried cassava, Kachumbari', 'Double portion', 2000, 'pkg_double', false, true],
    ['Diamond', 'Crispy cassava, kachumbari, spicy shikari, and avocado juice.', 'Fried cassava, Kachumbari, Shikari, Avocado juice', 'Rich combo + juice', 3000, 'pkg_diamond', true, true],
    ['Gold', 'Larger portion with kachumbari, shikari, avocado juice, and extra add-on.', 'Larger portion, Kachumbari, Shikari, Avocado juice, Extra add-on', 'Large feast + juice', 4000, 'pkg_gold', true, false],
    ['Platinum', 'Largest platter with full add-ons and large avocado juice.', 'Largest portion, Full add-ons, Large avocado juice', 'XL platter + large juice', 5000, 'pkg_platinum', true, true]
  ];

  for (const [name, desc, ing, portion, price, img, feat, pop] of packages) {
    await pool.query(
      `INSERT INTO packages (name, description, ingredients, portion_size, price_tzs, image_key, is_featured, is_popular, is_active)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, TRUE)
       ON CONFLICT (name) DO NOTHING`,
      [name, desc, ing, portion, price, img, feat, pop]
    );
  }
  await pool.end();
}

seed().catch((err) => {
  console.error(err);
  process.exit(1);
});
