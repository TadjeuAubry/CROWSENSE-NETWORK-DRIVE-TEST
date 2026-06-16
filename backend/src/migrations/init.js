const sequelize = require('../config/db');
const { Session, Reading, CoveragePrediction } = require('../models');

/**
 * Database Migration Initialization runner.
 * Connects to Postgres and synchronizes table definitions based on Sequelize schemas.
 */
async function migrate() {
  try {
    console.log('Connecting to PostgreSQL database for migration synchronization...');
    await sequelize.authenticate();
    console.log('Database connection authenticated successfully.');

    console.log('Synchronizing tables schemas (force: false)...');
    
    // sync() will create tables if they do not exist
    await sequelize.sync({ force: false });
    
    console.log('Database schemas created successfully.');

    // Seed baseline predictions if absent
    const count = await CoveragePrediction.count();
    if (count === 0) {
      console.log('Seeding baseline coverage predictions...');
      const defaultZones = [
        { zone_id: 'zone_0_0', coverage_class: 'Good Coverage', rsrp_threshold: -78 },
        { zone_id: 'zone_1_0', coverage_class: 'Average Coverage', rsrp_threshold: -85 },
        { zone_id: 'zone_0_1', coverage_class: 'Good Coverage', rsrp_threshold: -70 },
        { zone_id: 'zone_0_-1', coverage_class: 'Poor Coverage', rsrp_threshold: -108 },
        { zone_id: 'zone_1_1', coverage_class: 'Coverage Hole', rsrp_threshold: -115 }
      ];
      await CoveragePrediction.bulkCreate(defaultZones);
      console.log('Baseline coverage zones seeded.');
    }

    console.log('Database Migration completed successfully.');
    process.exit(0);
  } catch (error) {
    console.error('Migration failed:', error);
    process.exit(1);
  }
}

// Run if called directly
if (require.main === module) {
  migrate();
}

module.exports = migrate;
