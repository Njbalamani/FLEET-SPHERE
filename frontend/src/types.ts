export type Role =
  | 'SUPER_ADMIN'
  | 'FLEET_MANAGER'
  | 'OPERATIONS_MANAGER'
  | 'DRIVER'
  | 'MAINTENANCE_ENGINEER'
  | 'FINANCE_OFFICER'

export interface User {
  id: string
  email: string
  fullName: string
  phone?: string
  employeeCode?: string
  department?: string
  jobTitle?: string
  role: Role
  active: boolean
  lastLoginAt?: string
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresInMs: number
  user: User
}

export interface PagedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type VehicleStatus = 'AVAILABLE' | 'ASSIGNED' | 'IN_SERVICE' | 'OUT_OF_SERVICE' | 'INACTIVE'
export type VehicleCategory =
  | 'SEDAN'
  | 'SUV'
  | 'VAN'
  | 'TRUCK'
  | 'BUS'
  | 'MOTORCYCLE'
  | 'REFRIGERATED'
  | 'HEAVY_EQUIPMENT'
  | 'OTHER'

export interface Vehicle {
  id: string
  vin: string
  registrationNumber: string
  make: string
  model: string
  modelYear: number
  category: VehicleCategory
  status: VehicleStatus
  odometerKm: number
  registrationExpiry?: string
  insuranceProvider?: string
  insurancePolicyNumber?: string
  insuranceExpiry?: string
  color?: string
  createdAt: string
}

export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED'
export type DriverStatus = 'ACTIVE' | 'SUSPENDED' | 'INACTIVE'

export interface Driver {
  id: string
  userId: string
  fullName: string
  email: string
  licenseNumber: string
  licenseIssuer?: string
  licenseExpiry: string
  verificationStatus: VerificationStatus
  status: DriverStatus
  available: boolean
  performanceScore: number
  totalTrips: number
  onTimeDeliveries: number
  hireDate?: string
  createdAt: string
}

export type TripStatus = 'REQUESTED' | 'APPROVED' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'

export interface Trip {
  id: string
  tripNumber: string
  title: string
  requestedByUserId: string
  requestedByName: string
  vehicleId?: string
  vehicleRegistration?: string
  driverId?: string
  driverName?: string
  pickupLocation: string
  destinationLocation: string
  scheduledDeparture: string
  scheduledArrival: string
  actualDeparture?: string
  actualArrival?: string
  distanceKm?: number
  status: TripStatus
  cancellationReason?: string
  completionNotes?: string
  cargoDescription?: string
  createdAt: string
}

export interface Route {
  id: string
  routeNumber: string
  name: string
  origin: string
  destination: string
  originLatitude?: number
  originLongitude?: number
  destinationLatitude?: number
  destinationLongitude?: number
  distanceKm: number
  estimatedMinutes: number
  tollCost: number
  status: string
  waypoints?: string
  createdAt: string
}

export interface GpsPosition {
  id: string
  vehicleId: string
  tripId?: string
  routeId?: string
  latitude: number
  longitude: number
  speedKph?: number
  headingDegrees?: number
  recordedAt: string
  simulated: boolean
}

export interface FuelRecord {
  id: string
  vehicleId: string
  vehicleRegistration: string
  tripId?: string
  purchaseDate: string
  liters: number
  pricePerLiter: number
  amount: number
  odometerKm?: number
  station?: string
  paymentReference?: string
  createdAt: string
}

export interface FuelAlert {
  id: string
  vehicleId: string
  vehicleRegistration: string
  type: string
  message: string
  observedValue: number
  thresholdValue: number
  acknowledged: boolean
  occurredAt: string
}

export interface FuelEfficiency {
  vehicleId: string
  registrationNumber: string
  recordCount: number
  totalLiters: number
  totalAmount: number
  distanceKm: number
  kmPerLiter: number
  litersPer100Km: number
  averagePricePerLiter: number
}

export interface MaintenanceSchedule {
  id: string
  vehicleId: string
  registrationNumber: string
  serviceType: string
  dueDate: string
  dueOdometerKm?: number
  status: string
  notes?: string
  createdAt: string
}

export interface RepairRequest {
  id: string
  vehicleId: string
  registrationNumber: string
  description: string
  priority: string
  status: string
  assignedToUserId?: string
  assignedToName?: string
  requestedAt: string
  resolvedAt?: string
}

export interface MaintenanceRecord {
  id: string
  vehicleId: string
  registrationNumber: string
  repairRequestId?: string
  serviceType: string
  serviceDate: string
  description: string
  cost: number
  odometerKm?: number
  vendor?: string
  downtimeMinutes: number
  completedByUserId?: string
  createdAt: string
}

export interface SparePart {
  id: string
  sku: string
  name: string
  quantityInStock: number
  unitCost: number
  reorderLevel: number
}

export interface Customer {
  id: string
  name: string
  email?: string
  phone?: string
  address?: string
  company?: string
  active: boolean
  createdAt: string
}

export interface Shipment {
  id: string
  trackingNumber: string
  customerId: string
  customerName: string
  tripId?: string
  tripNumber?: string
  origin: string
  destination: string
  weightKg?: number
  scheduledDelivery?: string
  deliveredAt?: string
  status: string
  deliveryConfirmation?: string
  recipientName?: string
  createdAt: string
}

export type ExpenseCategory = 'FUEL' | 'MAINTENANCE' | 'TRIP' | 'DRIVER_ALLOWANCE' | 'TOLL' | 'OTHER'
export type ExpenseStatus = 'PENDING' | 'APPROVED' | 'REJECTED'

export interface Expense {
  id: string
  category: ExpenseCategory
  amount: number
  expenseDate: string
  description: string
  vehicleId?: string
  tripId?: string
  driverId?: string
  submittedByUserId?: string
  status: ExpenseStatus
  approvedByUserId?: string
  approvedAt?: string
  rejectionReason?: string
  createdAt: string
}

export interface InvoiceLine {
  id: string
  description: string
  quantity: number
  unitPrice: number
  lineTotal: number
}

export interface Invoice {
  id: string
  invoiceNumber: string
  customerId: string
  customerName: string
  tripId?: string
  shipmentId?: string
  issueDate: string
  dueDate: string
  subtotal: number
  taxAmount: number
  totalAmount: number
  paidAmount: number
  status: string
  notes?: string
  lines: InvoiceLine[]
  createdAt: string
}

export interface Dashboard {
  totalVehicles: number
  activeVehicles: number
  availableVehicles: number
  inServiceVehicles: number
  totalDrivers: number
  availableDrivers: number
  ongoingTrips: number
  completedTrips: number
  totalShipments: number
  deliveredShipments: number
  delayedShipments: number
  fuelExpense: number
  maintenanceExpense: number
  approvedExpenseTotal: number
  invoicedRevenue: number
  collectedPayments: number
  fleetUtilizationPercent: number
  averageDriverPerformance: number
  monthlyReports: MonthlyReport[]
}

export interface MonthlyReport {
  month: string
  tripsCreated: number
  tripsCompleted: number
  shipments: number
  deliveries: number
  fuelExpense: number
  maintenanceExpense: number
  revenue: number
}

export interface NotificationItem {
  id: string
  type: string
  title: string
  message: string
  severity: 'INFO' | 'WARNING' | 'CRITICAL'
  read: boolean
  relatedEntityId?: string
  createdAt: string
}

export type ComplianceSeverity = 'INFO' | 'WARNING' | 'CRITICAL'

export interface ComplianceItem {
  type: 'VEHICLE_REGISTRATION' | 'VEHICLE_INSURANCE' | 'DRIVER_LICENSE'
  entityId: string
  reference: string
  subject: string
  expiryDate: string
  daysRemaining: number
  severity: ComplianceSeverity
}

export interface AuditLog {
  id: string
  actorEmail?: string
  action: string
  entityType: string
  entityId?: string
  details?: string
  ipAddress?: string
  createdAt: string
}
