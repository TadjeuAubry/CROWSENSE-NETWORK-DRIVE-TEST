const { DataTypes } = require('sequelize');
const sequelize = require('../config/db');
const Session = require('./Session');

/**
 * Reading Schema definition
 * Captures granular RF channel parameters and GPS telemetry.
 */
const Reading = sequelize.define('Reading', {
  id: {
    type: DataTypes.UUID,
    defaultValue: DataTypes.UUIDV4,
    primaryKey: true
  },
  session_id: {
    type: DataTypes.STRING,
    allowNull: false,
    references: {
      model: 'sessions',
      key: 'id'
    },
    onDelete: 'CASCADE',
    onUpdate: 'CASCADE'
  },
  timestamp: {
    type: DataTypes.BIGINT,
    allowNull: false,
    comment: 'Epoch timestamp in milliseconds recorded by client'
  },
  latitude: {
    type: DataTypes.DOUBLE,
    allowNull: false,
    validate: {
      min: -90.0,
      max: 90.0
    }
  },
  longitude: {
    type: DataTypes.DOUBLE,
    allowNull: false,
    validate: {
      min: -180.0,
      max: 180.0
    }
  },
  RSRP: {
    type: DataTypes.INTEGER,
    allowNull: false,
    comment: 'Reference Signal Received Power in dBm'
  },
  RSRQ: {
    type: DataTypes.INTEGER,
    allowNull: false,
    comment: 'Reference Signal Received Quality in dB'
  },
  SINR: {
    type: DataTypes.INTEGER,
    allowNull: false,
    comment: 'Signal-to-Interference-plus-Noise Ratio in dB'
  },
  RSSI: {
    type: DataTypes.INTEGER,
    allowNull: true,
    comment: 'Received Signal Strength Indicator in dBm'
  },
  cell_id: {
    type: DataTypes.STRING,
    allowNull: true,
    comment: 'Simulated or captured base transceiver tower cell identity'
  },
  operator_name: {
    type: DataTypes.STRING,
    allowNull: true
  },
  network_type: {
    type: DataTypes.STRING,
    allowNull: true,
    defaultValue: '5G'
  },
  gps_accuracy: {
    type: DataTypes.FLOAT,
    allowNull: true,
    defaultValue: 0.0
  }
}, {
  tableName: 'readings',
  timestamps: true,
  underscored: true
});

// Configure relationship associations
Session.hasMany(Reading, { foreignKey: 'session_id', as: 'readings', onDelete: 'CASCADE' });
Reading.belongsTo(Session, { foreignKey: 'session_id', as: 'session' });

module.exports = Reading;
