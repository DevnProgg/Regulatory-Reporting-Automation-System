# Dev run commands (reference)

## DB
createdb RegulatoryReportingSystem
psql -d RegulatoryReportingSystem -f db/init.sql

## Simulator
cd RealTimeDataSimulator
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
python main.py

## Calculation engine
cd Backend/calculation_engine
./mvnw spring-boot:run

## Core API
cd Backend/core_api
./mvnw spring-boot:run

## Frontend
cd frontend
npm install
npm run dev
