const { DataTypes } = require('sequelize');
const sequelize = require('../config/db');

/**
 * Session Schema definition
 * Represents a complete drive-test or stationary crowdsensed signal walk.
 */
const Session = sequelize.define('Session', {
  id: {
    type: DataTypes.STRING,
    primaryKey: true,
    allowNull: false,
    comment: 'Alphanumeric identifier mapped from either mobile device local Room database or UUID'
  },
  start_time: {
    type: DataTypes.DATE,
    allowNull: false,
    defaultValue: DataTypes.NOW
  },
  end_time: {
    type: DataTypes.DATE,
    allowNull: true
  },
  duration: {
    type: DataTypes.STRING,
    allowNull: true,
    comment: 'Readable session duration (e.g., 3m 45s)'
  },
  upload_status: {
    type: DataTypes.STRING,
    allowNull: false,
    defaultValue: 'Synced',
    validate: {
      isIn: [['Synced', 'Pending', 'Failed']]
    }
  }
}, {
  tableName: 'sessions',
  timestamps: true,
  underscored: true
});

module.exports = Session;
