const request = require('supertest');
const app = require('../src/server');

// Mock Sequelize database connection to verify endpoint routing structure
jest.mock('../src/config/db', () => {
  const { Sequelize } = require('sequelize-mock'); // Optional fallback, but we can also mock Sequelize directly!
  const mockDb = {
    authenticate: jest.fn().mockResolvedValue(true),
    sync: jest.fn().mockResolvedValue(true),
    define: jest.fn()
  };
  return mockDb;
});

jest.mock('../src/models', () => {
  return {
    Session: {
      findAll: jest.fn().mockResolvedValue([
        { id: 'session_mock_1', start_time: new Date(), duration: '3m 45s', upload_status: 'Synced' }
      ]),
      findByPk: jest.fn().mockResolvedValue(null),
      create: jest.fn().mockResolvedValue({ id: 'session_mock_1' })
    },
    Reading: {
      findAll: jest.fn().mockResolvedValue([]),
      bulkCreate: jest.fn().mockResolvedValue([])
    },
    CoveragePrediction: {
      findAll: jest.fn().mockResolvedValue([
        { id: 1, zone_id: 'zone_0_0', coverage_class: 'Good Coverage', rsrp_threshold: -78 }
      ])
    }
  };
});

describe('CrowdSenseNet Rest API Integrations', () => {
  
  describe('GET /api/sessions', () => {
    it('should return a JSON array list of synchronized telemetry sessions', async () => {
      const res = await request(app)
        .get('/api/sessions')
        .expect('Content-Type', /json/)
        .expect(200);

      expect(res.body.success).toBe(true);
      expect(res.body.data).toBeDefined();
    });
  });

  describe('GET /api/coverage', () => {
    it('should return 200 with standard list of signal predictions', async () => {
      const res = await request(app)
        .get('/api/coverage')
        .expect(200);

      expect(res.body.success).toBe(true);
      expect(res.body.data).toBeDefined();
    });

    it('should return geographic polygons when GeoJSON format query is specified', async () => {
      const res = await request(app)
        .get('/api/coverage?format=geojson')
        .expect('Content-Type', /json/)
        .expect(200);

      expect(res.body.type).toBe('FeatureCollection');
      expect(res.body.features).toBeDefined();
    });
  });

  describe('Sync Token Security Validation', () => {
    it('should deny readings upload if no secure authorization token is present', async () => {
      const res = await request(app)
        .post('/api/readings')
        .send({ rsrp: -85, lat: 3.84, lng: 11.50 })
        .expect(401);

      expect(res.body.error).toContain('Access Denied');
    });
  });
});
