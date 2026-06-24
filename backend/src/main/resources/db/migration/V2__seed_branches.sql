-- Seed a handful of branches so the system is usable out of the box.

INSERT INTO branch (id, name, address_line, city, postal_code, phone,
                    opening_time, closing_time, slot_duration_minutes, status,
                    version, created_at, updated_at)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Downtown Branch',
     '100 Market Street', 'Metropolis', '10001', '+1 212 555 0100',
     '09:00', '17:00', 30, 'ACTIVE', 0, now(), now()),

    ('22222222-2222-2222-2222-222222222222', 'Riverside Branch',
     '42 Riverside Drive', 'Metropolis', '10025', '+1 212 555 0142',
     '08:30', '16:30', 30, 'ACTIVE', 0, now(), now()),

    ('33333333-3333-3333-3333-333333333333', 'Uptown Branch',
     '900 North Avenue', 'Gotham', '20002', '+1 212 555 0190',
     '10:00', '18:00', 60, 'ACTIVE', 0, now(), now()),

    ('44444444-4444-4444-4444-444444444444', 'Airport Branch (Closed for renovation)',
     '1 Terminal Loop', 'Star City', '30003', '+1 212 555 0199',
     '07:00', '21:00', 30, 'INACTIVE', 0, now(), now());
