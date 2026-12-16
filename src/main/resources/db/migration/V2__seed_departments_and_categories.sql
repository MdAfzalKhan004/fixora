INSERT INTO departments (department_name, description, is_active, created_at)
VALUES
    ('Public Works & Roads', 'Maintenance of municipal roads, sidewalks, bridges, and surface repairs.', TRUE, CURRENT_TIMESTAMP),
    ('Municipal Water Board', 'Potable water distribution lines, leak repairs, and pressure management.', TRUE, CURRENT_TIMESTAMP),
    ('Power & Street Lighting', 'Electrical poles, junction boxes, feeder lines, and street light networks.', TRUE, CURRENT_TIMESTAMP),
    ('Sanitation & Solid Waste', 'Garbage collection, public bins, street sweeping, and illegal dumping cleanup.', TRUE, CURRENT_TIMESTAMP),
    ('Stormwater & Drainage', 'Stormwater drains, flood mitigation, and sewer overflow maintenance.', TRUE, CURRENT_TIMESTAMP);

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Road Damage', 'Potholes, cracked asphalt, sunken manholes, and damaged pedestrian walkways.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Public Works & Roads';

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Water Supply', 'Leaking distribution mains, low water pressure, and contaminated tap supply.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Municipal Water Board';

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Electricity Problems', 'Damaged junction boxes, exposed feeder lines, and localized grid outages.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Power & Street Lighting';

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Waste Management', 'Overflowing collection bins, missed curbside pickup, and illegal dumping.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Sanitation & Solid Waste';

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Street Lighting', 'Non-functional street lamps, flickering poles, and dark pedestrian crossings.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Power & Street Lighting';

INSERT INTO issue_categories (category_name, description, default_department_id, is_active, created_at)
SELECT 'Drainage', 'Clogged storm drains, waterlogging after rainfall, and open sewer overflows.', d.id, TRUE, CURRENT_TIMESTAMP
FROM departments d WHERE d.department_name = 'Stormwater & Drainage';
