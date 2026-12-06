package chlorine.diymultiblock.selftest;

import chlorine.diymultiblock.selftest.judge.ScenarioResult;
import chlorine.diymultiblock.selftest.scenario.Scenario;

/** Runs one scenario against the real world; RunSchedule calls it in order and contains its exceptions. */
public interface ScenarioDriver {

    void setUp(Scenario s) throws Exception;

    void tick(Scenario s, int t) throws Exception;

    ScenarioResult finish(Scenario s) throws Exception;

    void tearDown(Scenario s);
}
