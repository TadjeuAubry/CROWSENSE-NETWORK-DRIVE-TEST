const express = require('express');
const cors = require('cors');
const path = require('path');
const swaggerUi = require('swagger-ui-express');
const YAML = require('yamljs');
require('dotenv').config();

const sequelize = require('./config/db');
const apiRoutes = require('./routes/api');

const app = express();
const PORT = process.env.PORT || 3000;

// 1. Core middlewares configuration
app.use(cors());
app.use(express.json({ limit: '10mb' })); // Allows batch uploads which might be large
app.use(express.urlencoded({ extended: true }));

// 2. Serve static Admin dashboard files
app.use(express.static(path.join(__dirname, 'public')));

// 3. API Documentation (OpenAPI Swagger) Page
try {
  const swaggerDocument = YAML.load(path.join(__dirname, '../openapi.yaml'));
  app.use('/docs', swaggerUi.serve, swaggerUi.setup(swaggerDocument));
  console.log('Swagger API documentation initialized successfully at /docs');
} catch (err) {
  console.error('Warning: Failed to load OpenAPI YAML schema files:', err.message);
}

// 4. Register API Routes
app.use('/api', apiRoutes);

// Root route redirects to visual Admin Dashboard
app.get('/', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

// Self-healing database connection on startup
async function startServer() {
  try {
    console.log('Authenticating connection to central PostgreSQL...');
    await sequelize.authenticate();
    console.log('Postgres authentication successful.');

    // Sync schemas in development / fresh staging platforms
    const isDevelopment = process.env.NODE_ENV !== 'production';
    if (isDevelopment) {
      console.log('Synchronizing tables definitions with local Postgres configurations...');
      await sequelize.sync({ force: false });
      console.log('Tables synced.');
    }

    app.listen(PORT, () => {
      console.log(`====================================================`);
      console.log(`CrowdSenseNet API Server listening on port : ${PORT}`);
      console.log(`Developer Admin Dashboard accessible live at http://localhost:${PORT}`);
      console.log(`API Swagger Documentation accessible at http://localhost:${PORT}/docs`);
      console.log(`====================================================`);
    });
  } catch (error) {
    console.error('CRITICAL: Server bootstrapping failure:', error);
    process.exit(1);
  }
}

// Launch application if executed directly
if (require.main === module) {
  startServer();
}

module.exports = app; // Export for unit and integration testing libraries (Supertest)
