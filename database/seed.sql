-- Optional PostgreSQL seed data for FleetSphere.
-- The application's DataSeeder creates the full demonstration dataset (users, vehicles,
-- routes, trips, customers, shipments, expenses and invoices) when fleet.seed.enabled=true.
-- This script adds workshop reference inventory that is useful in a fresh database.

insert into spare_parts (id, sku, name, quantity_in_stock, unit_cost, reorder_level, created_at, updated_at)
values
  (gen_random_uuid(), 'OIL-5W30-4L', 'Engine oil 5W30 4L', 48, 42.00, 12, now(), now()),
  (gen_random_uuid(), 'FILTER-OIL-01', 'Oil filter universal', 64, 12.50, 20, now(), now()),
  (gen_random_uuid(), 'BRAKE-PAD-FR', 'Front brake pad set', 32, 78.00, 10, now(), now()),
  (gen_random_uuid(), 'TYRE-215-75R15', 'Tyre 215/75 R15', 24, 145.00, 8, now(), now()),
  (gen_random_uuid(), 'BATTERY-12V-80AH', 'Battery 12V 80Ah', 18, 210.00, 6, now(), now())
on conflict (sku) do nothing;
